# ADR-0009: Guest sandbox — restricted classloader plus translation-time File bridge

- **Status**: Accepted; trust-model framing superseded by ADR-0012
- **Date**: 2026-10-31
- **Updated**: 2026-11-02 (file-backed streams, per-access realpath check);
  2026-11-19 (framework reflection plus JUL/OkHttp linkage widening);
  2026-11-21 (runtime `INTERNET` mediation for DNS, sockets, TLS and HTTP(S))

## Context

Translation links guest DEX bytecode to the host JDK by ordinary JVM
linkage. That makes every host class the parent classpath carries reachable
from translated guest code: `java.io` streams and `java.nio.file` read and
write the real disk, `java.net` opens sockets, `Runtime`/`ProcessBuilder`
spawn processes, reflection reaches host class loaders, and the Tartine host
internals (`tartine.*`, ASM, Skija) are one `Class.forName` away. The
2026-10 audit's "virtual filesystem" finding asked for a real boundary, not
another dispatch table.

The interpreter's allowlist/deny-set cannot be reused: it decided at each
instruction boundary and consulted its own host-API table, and ADR-0008
removed the interpreter, so no dispatch seam remains. Re-deriving a
name-only deny list over plain JVM linkage would either over-deny (a
framework descriptor may mention a denied type such as `ClassLoader`) or
under-deny (one leaked `Class` object reopens the host). The replacement is
a policy table shared by two enforcement points plus narrow guest facades.

## Decision

Three decisions shape the boundary. One policy table
(`tartine.tx.SandboxPolicy`) feeds all of them.

### 1. Guest facades instead of type denial

Where a host surface is denied but libraries legitimately probe it, the
translator rewrites the call site to a narrow `tartine.guest.*` facade and
the policy lists the exact allowed members. This keeps the host type itself
unreachable (a guest name lookup still fails) while libraries see a
documented guest-safe answer:

- `GuestRuntime`: read-only `getRuntime`, `availableProcessors`,
  `totalMemory`, `freeMemory`, `maxMemory`, and a no-op `gc`.
  `exec`, `exit`, `halt`, shutdown hooks, and `load`/`loadLibrary` stay
  denied.
- `GuestSystem.getProperty`: a value allowlist (runtime identity, OS,
  separators, encodings, locale/timezone). Unknown keys return the caller's
  default because libraries catch exceptions differently; `setProperty`,
  `clearProperty`, and `getenv` stay denied.
- `GuestReflect`: reflection lookups and member access over guest-declared
  members and the framework's public `android.*` API; `setAccessible` stays
  guest-only (details below).
- `GuestClassLoader` and `GuestSandbox`: `Class.getClassLoader`,
  `ClassLoader.loadClass`/`getResources`/`getParent`, and the one-, two-,
  and three-argument `Class.forName`. Resources are empty, the parent is
  `null`, and a host loader is refused.
- `GuestServiceLoader`: always reports no providers.
- `GuestNetwork`, with `GuestSocket` and `GuestInetSocketAddress`: DNS,
  stream-socket, socket-factory/TLS and HTTP(S) URL operations check the app's
  `INTERNET` grant immediately before the host operation. Network metadata
  and configuration that cannot perform I/O remain ordinary Java.
- `GuestFileStreams` with `GuestFileInputStream`, `GuestFileOutputStream`,
  `GuestFileReader`, `GuestFileWriter`, `GuestPrintStream`, and
  `GuestPrintWriter`: the file-backed constructors the policy lists are
  rerouted to the subclasses, which open the `Vfs`-mapped host path and
  honor the read-only flag. Wrapping constructors (`PrintStream`/
  `PrintWriter` over an existing stream or writer) pass through; `Scanner`
  and `Formatter` file constructors stay denied.

`java.io.File` remains the one guest path type: `NEW java/io/File` and every
instance call are rewritten to `GuestFile`/`GuestFiles` over `Vfs`. The
file-backed `java.io` stream/writer constructors above are rerouted too, so
Kotlin's `File.readText()`/`readBytes()` work. Deeper path/handle surfaces
(`toPath`, `toURI`, `toURL`, `deleteOnExit`, `createTempFile`, `listRoots`,
`FileDescriptor`, `RandomAccessFile`, channels, and `java.nio.file`) stay
denied.

Every access (File bridge and stream constructors) rechecks the real path
against the mount's real root (`Policy.secureTarget`): a symlink or junction
inside a mounted folder cannot point outside it, and a write also resolves a
dangling final link before the host creates its target. `..` filtering alone
is not enough.

### 2. The declaring-class gate for reflection

A reflection lookup or member use is allowed only when its declaring class
was loaded by the guest `TranslatedLoader` or belongs to the framework's
`android.*` API. Real host classes (`java.*`, `tartine.*`, bundled host
libraries) are outside the guest universe. The framework exception is the
2026-11-19 widening: kotlinx-coroutines resolves `Handler.createAsync` by
reflection and reflectively calls `Looper.getMainLooper`, and those
`android.*` classes are host-compiled framework code, not host internals.

- `getDeclared*` and `newInstance` require a guest or framework receiver,
  because they enumerate the receiver's own members; a real host receiver is
  a named denial.
- Plural lookups (`getMethods`, `getFields`, `getClasses`) filter
  host-declared results.
- The inheritance-aware singular lookups (`getMethod`, `getField`) answer
  Java's "not found" (`NoSuchMethodException`/`NoSuchFieldException`) so a
  guest class that inherits `Object.toString` behaves as if the host member
  does not exist.
- Member access (`Method.invoke`, `Constructor.newInstance`,
  `Field.get*`/`set*`) permits guest and framework members and refuses a
  real host member with a named `SandboxDenied`, re-checking at the point of
  use because a `Method` object can outlive the lookup that produced it.
  `setAccessible`/`trySetAccessible` stay guest-only, so framework private
  state keeps its AOSP access checks.

Metadata types (`Method`, `Field`, `Constructor`, `Parameter`, `Modifier`,
`Array`, `InvocationTargetException`) stay loadable because guest signatures
mention them.

### 2a. Linkage widening without a capability claim

OkHttp construction and kotlinx-coroutines' `Dispatchers.Main` lookup drove a
second group of policy additions. They follow ADR-0012: the boundary exists
for linkage compatibility and accident prevention, not confidentiality, so a
type that libraries merely *mention* or *store* is allowed while unrelated
host capabilities stay denied:

- `java.util.logging.Logger`/`Level` (OkHttp's logging platform; JUL is also
  Tartine's diagnostics backend), while `LogManager`/`FileHandler` stay
  denied.
- `java.net.Proxy`/`ProxySelector`/`SocketAddress` (reference-only proxy
  metadata OkHttp stores and queries while constructing a client).
- The `java.nio.channels.Channel`/`ReadableByteChannel`/`ByteChannel`
  interfaces (return-type linkage), while file/socket channels stay denied.
- `javax.net.*` (Android's TLS/socket-factory API; operations that perform
  network I/O use the runtime gate below) and
  `javax.security.auth.x500.*` (`X509Certificate.getSubjectX500Principal`).
- `Thread.getStackTrace` (caller logging); `getAllStackTraces` and the
  loader/thread-control members stay denied. `java.lang.reflect.Proxy`,
  `ClassLoader`/`URLClassLoader`, and `java.lang.invoke` remain denied.

### 2b. Android's network API with a runtime permission gate

The supported `java.net` DNS/address/stream-socket/HTTP(S) URL types and
`javax.net` factories/TLS types link normally instead of producing a blanket
translation-time network denial. `SandboxPass` rewrites operations that can
resolve a name, connect or exchange data to `GuestNetwork`. It rewrites
connected `Socket` and resolving `InetSocketAddress` construction to guest
subclasses whose super-call arguments check permission first, before the JDK
constructor can perform DNS or connect. Metadata/configuration calls that
cannot perform I/O pass through unchanged.

`GuestNetwork` calls `PermissionManager.networkAllowed()`, a non-prompting
`check` of `android.permission.INTERNET`. Because `INTERNET` is normal, a
manifest declaration grants it at install time; an undeclared permission
denies the operation with `SocketException`, an `IOException` subclass that
existing application handlers already catch. Supported URL access is HTTP(S)
only: file/archive URL handlers cannot bypass the Vfs.

Datagram/multicast/server sockets, socket implementations, Unix-domain
addresses, `java.net.http`, `java.net.spi` and network NIO channels remain
named network gaps until their Android behavior and permission chokepoints
are implemented. Host network configuration hooks and `URLClassLoader` stay
denied; these are compatibility guards, not a claim of hostile-code isolation.

### 3. Linkage without exposure

The loader serves two audiences with different rules:

- Plain `loadClass` is the JVM linkage path. It may resolve any host type
  through the parent, because the verifier must resolve every descriptor a
  translated class mentions — including denied types such as `ClassLoader`
  in a framework method signature. Without this, linking androidx/Compose
  classes fails with `NoClassDefFoundError`.
- Every guest-reachable lookup (`loadGuestClass`, `GuestClassLoader`,
  `GuestSandbox`) applies the allowlist first and raises a named
  `ClassNotFoundException` (`Tartine: sandbox denied: …`). Guest code cannot
  obtain the loader itself: `Class.getClassLoader` is rewritten to
  `GuestReflect`, `tartine.*` is denied to the guest, and `SandboxPass`
  rewrites `ClassLoader` type instructions to `GuestClassLoader` while
  denying `NEW`.

Guest dex classes may never define reserved names (`java.*`, `javax.*`,
`android.*`, `tartine.*`, `org.xmlpull.*`, `dalvik.*`, `libcore.*`, `jdk.*`,
`sun.*`), and class-level metadata (superclass, interfaces, field
descriptors, guest `java.io.File` subclasses) is checked before define.

### Enforcement points

1. **`tartine.tx.TranslatedLoader`** is guest-first: a name the dex set
   defines always resolves by translation; other names follow decision 3.
2. **`tartine.tx.SandboxPass`** sits between the method writer and the
   frame-computing `ClassWriter`, so rewrites are what `COMPUTE_FRAMES`
   verifies. Denied instructions (unsupported network families, processes,
   non-file streams, `FileDescriptor`/channels, `java.nio.file`, denied
   reflection operations, host internals, method handles, dynamic constants,
   denied return types) raise `SandboxDenied`, which the two-pass translator
   turns into the method's named `UnsupportedOperationException` gap stub —
   except network-capability denials, whose stub throws `IOException`
   (declared in the throws clause) so a guest sees the failure a device
   without network produces; class-level denials surface as a named
   `ClassNotFoundException`. Supported network I/O does not reach this gap
   path: its facade performs the runtime `INTERNET` check instead.

## Consequences

- An APK's file access can only reach `Vfs` mounts; supported network I/O is
  mediated by the runtime permission table, and every other unsupported host
  capability fails loudly at first use with a named gap, preserving the
  project's gap-driven loop. The Compose probe (`mise run gui`) reaches
  `window ready` with no sandbox denial in the trace.
- The sandbox is a linkage and accident boundary, not a capability or
  security system (ADR-0012): the `framework` module runs as trusted host
  code and may use the full JDK on the guest's behalf, and the guest shares
  the host JVM, process, and user account. It is not intended to contain a
  malicious APK. Native/ARM code is still out of scope.
- `java.lang.invoke` stays denied, including method handles. Dynamic proxies
  (`java.lang.reflect.Proxy`) are denied as a type; a guest-interface-only
  `GuestProxy` facade is the path to Retrofit-style support if it becomes a
  probe wall, and must itself require guest-loaded interfaces.
- The policy table is deliberately conservative; adding a host API means
  adding it to `SandboxPolicy` (and usually a loader/pass test) rather than
  relying on the parent classpath.
