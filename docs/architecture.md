# Tartine architecture notes

Design decisions and roadmap for the runtime. Operational guidance (toolchain,
verification, commit convention, third-party policy) stays in `AGENTS.md`;
this document and the `adr/` records capture the *why*.

## Goal

Run Android APKs natively on desktop (Windows/Mac/Linux): no QEMU, no
container/VM image (i.e. not Anbox/Waydroid/Emulator). Wine-like
translation layer instead. Reference prior art before designing:
GitLab `android_translation_layer/android_translation_layer`
(bionic_translation + art_standalone, Linux-only).

## APK to execution pipeline

- APK is a signed ZIP: `AndroidManifest.xml` (binary XML, use
  `aapt2 dump`/`apktool`), `classes.dex` (+`classes2.dex`… multidex),
  `resources.arsc`, `res/`, `assets/`, `lib/<abi>/*.so`, `META-INF/`.
- Compiled resources are decoded host-side by the same readers as the
  manifest (ADR-0015): `BinaryXml` carries each attribute's `android`
  resource id, `ResourceTable` reads bags (styles/themes) and selects
  values by density and platform level, and `Main` installs the app table
  behind `tartine.fw.AppResourceHost`. The framework consumes that seam,
  never raw AXML: `Resources`/`Theme`/`TypedArray` resolve values and
  styled attributes, `XmlResourceParserImpl` replays a layout as the
  pull-parser + `AttributeSet` contract, and `LayoutInflater` builds the
  view tree (factories, parent-generated `LayoutParams`,
  `onFinishInflate`). The `android.widget` subset the layout probe needs is
  ported (ADR-0015): `LinearLayout`/`FrameLayout`/`ScrollView`/`TextView`/
  `ImageView`/`Button`/progress bars and friends inflate, measure, layout
  and draw, so `apks/app-debug-layout-xml.apk` renders end to end.
  Drawables (color/shape/gradient/inset/layer/state-list/ripple/vector and
  bitmap-backed assets) load from XML or encoded resources. `BitmapFactory`
  decodes through the renderer seam and `Canvas.drawBitmap` replays the image
  with source/destination rectangles and paint sampling.
- DEX != JVM bytecode, never load it directly: register-based (frames
  fixed at creation, up to v65535, typically <16), 16-bit code units,
  whole-app shared pools (string/type/proto/field/method); JVM is
  stack-based per-class files with ~different opcodes. Spec:
  `source.android.com/docs/core/runtime/dalvik-bytecode`, `/dex-format`.
- Dalvik (old JIT) is superseded by ART (AOT via on-device `dex2oat` +
  JIT/GC); both execute DEX so Dalvik-targeted apps run on ART with edge
  cases. Stock ART is not desktop-portable: it depends on Bionic, Binder
  IPC, Zygote fork model, system services.
- VM strategy: **translate DEX to JVM bytecode** (`tartine.tx`), the only VM
  since 2026-10-29 (ADR-0008; interpreter-first per ADR-0001 is superseded).
  The translator emits classfile v49 (StackMapTable-free — the old
  type-inferencing verifier covers it) with `COMPUTE_FRAMES` and a
  DEX-hierarchy `getCommonSuperClass`; dex2jar/Enjarify are the oracles. It
  reached parity with the interpreter on the fixture app, so the interpreter
  (`tartine.vm`, `irun`/`igui`, `VmTest`) was deleted rather than maintained
  alongside. Unknown constructs surface as the framework skeleton's named gap
  (`UnsupportedOperationException("Tartine: not implemented: <signature>")`)
  — the gap-driven loop survives.
- First run installs a translation cache (ADR-0017):
  `tartine.fw.InstallationManager` owns
  `<Tartine root>/installations/<safe-package>/`, keyed by the APK's SHA-256
  plus the translator semver. Before every install,
  `tartine.apk.ApkSignature` verifies the APK with apksig (v1/v2/v3/v3.1)
  and stores the signer certificate SHA-256 in `install.properties`; an
  unsigned, tampered or differently signed APK is refused, so updates must
  come from the same signer (ADR-0018). `tartine.tx.Installer` sweeps every
  unique DEX class into `classes.jar` (sandbox-denied or untranslatable
  classes are skipped), using up to four workers by default
  (`install.threads`, capped at the available processors). Each worker owns
  its `ReferenceResolver`; the caller writes entries in dex order and
  serializes progress updates, so output does not depend on scheduling.
  `TranslatedLoader` reads cached bytes before
  falling back to lazy per-class translation, so later runs do no
  translation work for installed classes. `run` reports the sweep with a
  console bar and `gui` with a Swing progress dialog; `install.progress`
  and `--no-progress` control both.
- The instruction model is a pre-resolved IR: `Insn.reference` is typed
  (`MethodRef`/`FieldRef`/`TypeRef`/`StringRef`) and payload users carry the
  decoded payload's index, so translation never re-parses smali-like text.
  `tartine.tx.ReferenceResolver` resolves those refs guest-dex-first, then by
  host reflection: it finds a field's real declaring class (including host
  ancestors), classifies interface owners, accepts signature-polymorphic
  `MethodHandle`/`VarHandle` calls and array owners, and powers `mise run refs`
  — an up-front census of unresolved references. The census reports; it does
  not gate lazy translation. During a probe wall, grep the census for the
  failing signature: a hit names the missing class/member to port, a miss
  points at behavior or translation rather than linkage.
- `android.jar` bodies are all `throw new RuntimeException("Stub!")`
  (verified via `javap -c`): reuse it for hierarchy/signatures/constants
  only, never behavior. Devices have no `android.jar` — they ship
  `framework.jar` with real DEX, but it needs natives/Binder/preloaded
  state and is not reusable on desktop; don't go there.
  **`android.jar` is a build input for skeleton regeneration only** (ADR-0008):
  the `fw-tools` module parses the LOCAL SDK jar (matching API **36**, the
  level Tartine models) into the `framework` module's android.* skeletons.
  The runtime never reads the jar. Maven's `com.google.android:android`
  artifact is API 16 and useless. True constants (`View.VISIBLE = 0`) read
  fine; runtime fields (`VERSION.SDK_INT`) have no value in the jar and are
  supplied by us (`android.os.Build.VERSION.SDK_INT = 36`). Even pure-Java
  utils (SparseArray) drag `com.android.internal` deps — port their semantics
  as framework Java, don't compile AOSP sources. (`d8` exists in local
  build-tools; compiling framework Java to DEX stays deferred — it needs full
  opcodes + JNI answers anyway.)
- `android.*` is reimplemented (not stubbed): Activity/lifecycle,
  `AssetManager`/resources, Binder-based services, Bionic/libc shims, and
  `lib/<abi>` native libs (ARM `.so` needs same-arch APK or binary
  translation) are ported into the `framework` module as each wall needs
  them. Framework-in-Java (below) is now the mechanism; the old "framework
  objects allocate as interpreter placeholders with no-op `<init>`" model
  is gone with `tartine.vm`.
- Translation resolves guest `android.*` against the `framework` module and
  allowlisted host `java.*`/`javax.*` classes by ordinary JVM linkage: the
  interpreter's per-instruction dispatch seam is gone with `tartine.vm`;
  reflection reaches only guest-declared members through the `GuestReflect`
  facade, and host-declared ones stay filtered/denied.
  The sandbox is ClassLoader-level (ADR-0009) and is a compatibility/accident
  boundary, not a security boundary (ADR-0012): `TranslatedLoader` is guest-first
  and applies `SandboxPolicy` to every guest-reachable lookup, while plain
  JVM linkage may resolve a denied host type that appears only in a
  translated signature (for example `ClassLoader` in a framework method).
  `SandboxPass` rewrites `java.io.File` through the `Vfs` bridge, routes DNS,
  socket/TLS and HTTP(S) operations through the `INTERNET`-checking
  `GuestNetwork` facade, and turns other denied host surfaces (unsupported
  network families, processes, raw streams, NIO paths/channels, reflection
  operations, host internals) into the method's named gap. See "Sandbox"
  below for the facade allowlist.

## Framework in Java (2026-10 audit adoption, user-approved)

- The android.* framework is real Java classes. Skeletons carry exact
  signatures from the LOCAL SDK `android.jar` (generator, dev-time, in the
  `fw-tools` module) into a `framework` Gradle module; every unimplemented
  body throws
  `UnsupportedOperationException("Tartine: not implemented: <signature>")`
  — the gap-driven loop survives verbatim. Behavior is implemented in plain
  Java there; AOSP/Robolectric/layoutlib stay read-only references (never
  runtime deps).
- Dispatch is plain JVM linkage (no adapter): a translated guest class either
  overrides a framework method (its translated bytecode runs) or inherits the
  skeleton, which throws the named gap. Guest classes extending android.* are
  ordinary subclasses on the same classloader.
- Host appearance: `theme.mode` (`auto`/`light`/`dark`) resolves once at
  startup to `tartine.fw.ThemeMode`; `Resources` writes it into the guest
  `Configuration.uiMode` night bit, so `isSystemInDarkTheme()` and app theme
  selection see the desktop preference. Auto detection is best-effort
  (Windows registry, macOS defaults, GNOME/KDE) and falls back to light.
- New framework behavior is written in the framework module only.
- Never port framework behavior from memory. Read the AOSP source first and
  cite the exact file + method in the porting comment (see
  `ViewGroup.getChildAt`). Stale-memory ports are how `getChildAt`
  regressed: current AOSP returns null out of range; older releases threw.
  When memory and source disagree, source wins; pin the parity with a test.
- Local source refs (read-only, machine-local, never commit absolute local
  paths into tracked docs — they leak the username): the OpenCode temp root's
  `refs\` folder, i.e. `%LOCALAPPDATA%\Temp\opencode\refs\`. Shallow
  blobless `--sparse` clones, `core.autocrlf=false`. The dir sits under the
  opencode temp root, so the OS may purge it — re-clone if missing.
- Migration order follows the probe walls (measure → layout → draw): port
  the class a wall needs instead of stubbing more of it. Run `mise run refs`
  first: a census hit names the missing linkage, a miss means the wall is
  behavior (or translation) rather than a missing symbol.
- Batch wall ports: when a wall's family has a clear shape (listener
  add/remove pairs, getters returning constants, service-name dispatch arms,
  no-op setters), port the WHOLE family from the AOSP source in one pass.
  Stop batching when shapes stop being uniform.
- Generator state: `SkeletonGen`/`Sdk`/`FwIndex`/`Imports` live in the
  dev-time `fw-tools` module (never on the runtime classpath); see AGENTS for
  current behavior and deletion+regen refresh rules. `SkeletonGen` runs the
  shared `Imports` pass over each emitted file, so regenerated skeletons use
  simple names + imports instead of fully-qualified names.
- Translator: ASM emitting classfile version 49 (no
  StackMapTable — the old type-inferencing verifier covers it), with
  dex2jar/Enjarify as oracles, `COMPUTE_FRAMES` and a DEX-hierarchy
  `getCommonSuperClass`. It is the only VM since 2026-10-29 (ADR-0008): the
  interpreter is gone.
- Scope cap: pure-DEX apps only. ARM `.so` (Bionic) can't load on desktop
  JVMs — Flutter, most games and native-code apps excluded until binary
  translation exists.
- References only, no runtime deps: Robolectric shadow patterns, AOSP
  layoutlib, Paparazzi as golden-frame oracle in a separate dev-time module.

## Sandbox (ADR-0009)

- Scope: a compatibility and accident boundary, not a security boundary
  (ADR-0012). Guest code shares Tartine's JVM, process, and OS user, so the
  sandbox keeps it on the Vfs and makes host access explicit; it does not
  contain a malicious APK.
- Boundary: `TranslatedLoader` is guest-first. Guest-reachable lookups
  (`loadGuestClass`, `GuestClassLoader`, `GuestSandbox`) apply
  `SandboxPolicy`; plain `loadClass` is the JVM linkage path and may resolve
  a denied host type that appears only in a translated signature, so
  framework descriptors link without exposing the type to guest code.
  `SandboxPass` checks class metadata and every instruction at translation
  time; a denial becomes the method's named gap. `java.io.File` remains the
  sole guest path type; the file-backed `java.io` stream/writer constructors
  are rerouted through the same Vfs bridge. Supported network operations are
  permission-mediated; NIO paths/channels, unsupported network families,
  processes, reflection internals, and host internals stay denied.
- `tartine.guest.GuestRuntime`: `getRuntime`, `availableProcessors`,
  `totalMemory`, `freeMemory`, `maxMemory`, and a no-op `gc`. `exec`,
  `exit`, `halt`, shutdown hooks, and `load`/`loadLibrary` stay denied.
- `tartine.guest.GuestSystem.getProperty`: value allowlist for runtime
  identity (`java.version`, `java.vendor`, `java.vm.*`,
  `java.specification.*`, `java.class.version`), OS
  (`os.name`/`arch`/`version`), separators (`file.separator`,
  `path.separator`, `line.separator`), encodings (`file.encoding`,
  `native.encoding`, `sun.jnu.encoding`), and locale/timezone
  (`user.language`, `user.country`, `user.variant`, `user.timezone`). Every
  other key returns the caller's default; `setProperty`, `clearProperty`,
  and `getenv` stay denied.
- `tartine.guest.GuestReflect`: `getDeclared*`, `getMethod(s)`,
  `getField(s)`, `getConstructor(s)`, `getClasses`, `newInstance`,
  `Method.invoke`, `Constructor.newInstance`, `Field.get*`/`set*`, and
  `setAccessible`/`trySetAccessible`. A member is allowed only when its
  declaring class is guest-loaded. Plural lookups filter host members and
  the inheritance-aware singular lookups answer `NoSuchMethodException`/
  `NoSuchFieldException` for them; member access re-checks and raises a
  named denial.
- `tartine.guest.GuestClassLoader` and `tartine.guest.GuestSandbox`:
  `Class.getClassLoader`, `ClassLoader.loadClass`, `ClassLoader.getResources`,
  `ClassLoader.getParent`, and the one-, two-, and three-argument
  `Class.forName`. The loader must be a `GuestClassLoader`; a host loader is
  refused. Resource lookups are empty and the parent is `null`.
- `tartine.guest.GuestServiceLoader`: `ServiceLoader.load`,
  `loadInstalled`, `iterator`, `stream`, `findFirst`, `findNext`, and
  `reload`. Discovery always reports no providers and never instantiates
  one.
- `tartine.guest.GuestNetwork`, `GuestSocket` and `GuestInetSocketAddress`:
  DNS, stream-socket connect/data calls, socket factories, TLS handshakes and
  HTTP(S) URL operations check `PermissionManager.networkAllowed()` before
  host I/O. Connected constructors check in a super-call argument before the
  JDK can resolve or connect. Metadata/configuration passes through; denial
  is `SocketException` (an `IOException`), and non-HTTP(S) URL handlers stay
  denied so they cannot bypass the Vfs. Datagram/server sockets, network NIO
  channels, `java.net.http` and `URLClassLoader` remain named gaps.
- `tartine.guest.GuestFileStreams` with its `GuestFileInputStream`,
  `GuestFileOutputStream`, `GuestFileReader`, `GuestFileWriter`,
  `GuestPrintStream`, and `GuestPrintWriter` subclasses: the listed
  file-backed constructors are rewritten to the subclass, which opens the
  Vfs-mapped host path and refuses writes on a read-only mount before the
  host stream opens. Wrapping constructors pass through; `Scanner` and
  `Formatter` file constructors stay denied.

## Permissions and consent (ADR-0013)

- `tartine.fw.PermissionManager` is the per-app table: package name,
  manifest-declared `<uses-permission>` entries, target SDK, and persisted
  grant/deny decisions under `<root>/permissions/<package>.properties`.
  `Main.txLaunch` configures it before guest code runs; with no app
  configured it answers granted, which keeps framework-only runs and the
  Vfs tests unchanged.
- Three chokepoints reach it: the framework APIs (`Context.checkSelfPermission`
  and friends, `Activity.requestPermissions`/`onRequestPermissionsResult`,
  `PackageManager` permission queries), the file bridge
  (`GuestFiles`/`GuestFileStreams`), and the network facade (`GuestNetwork`
  plus the guest socket/address constructors), because file and network
  operations bypass the framework into the host JDK.
- Rules: normal and declared app-defined permissions grant at install;
  declared dangerous ones prompt (GUI: a Swing dialog; headless: deny
  without recording, so a later GUI run can ask); signature and undeclared
  stay denied; target API < 23 means install-time grants. `PermissionPrompt`
  is the host seam, consent not enforcement (ADR-0012).
- Shared storage (`/sdcard`, `/storage/emulated/0`) needs a granted
  read/write or all-files permission; app-specific external dirs and
  app-private `/data` stay free. Denied reads look nonexistent, denied
  writes are `SecurityException`. The gate is active only when configured.
- `INTERNET` is normal: declared means install-time granted, undeclared means
  denied, and the network facade uses non-prompting `check`. Denial is an
  `IOException` subclass before host I/O. The supported surface is DNS,
  stream sockets/factories, TLS and HTTP(S) URLs; file/archive URL handlers
  and unsupported network families do not become unmediated host access.

## Activities and navigation (ADR-0016)

- `tartine.fw.ActivityTaskManager` is the per-app activity table, installed
  the same way as `PermissionManager`: `Main.txLaunch` publishes the
  manifest's `<activity>`/`<activity-alias>` declarations (class, alias
  target, theme, intent filters) before guest code runs. It resolves an
  `Intent` — explicit `ComponentName` first, then package-restricted implicit
  matching on action, categories and data scheme — answers declaration themes
  (activity, alias target, then application), and dispatches launches and
  `Activity.finish()` through a host seam. No table or no host keeps both a
  logged no-op, so framework-only runs are unchanged.
- `tartine.GuestActivities` is the host task: a stack of activities, their
  lifecycle transitions and the single `ViewRootImpl` they share. Launching
  pauses the top, creates/starts/resumes the newcomer, stops the
  predecessor, then swaps the decor on the same root (the GLFW window, GL
  surface and input routing never change). Nested starts/finishes requested
  inside lifecycle callbacks join a FIFO queue and run after the current
  lifecycle transaction. Finishing the top resumes the next; an empty task
  closes the window. Failed launches destroy the newcomer and resume the
  predecessor.
- Resolution stays same-app: external components and unmatched implicit
  intents are logged no-ops rather than crossing the one-app window boundary.
  The minimal `Intent` surface covers navigation (action, data/scheme, type,
  flags, component, categories, `Bundle` extras, copies, `filterEquals`,
  `resolveActivity`); parcel serialisation, selectors and URI parsing remain
  named gaps. Lifecycle fidelity is partial: no `onRestart`, saved state
  across switches, `startActivityForResult` or launch modes yet.

## Virtual filesystem (decided 2026-10)

- Seam: `tartine.runtime.Vfs` maps guest absolute paths to host paths;
  unmapped paths resolve to `null` and the `java.io.File` bridge
  (`tartine.guest.GuestFile`/`GuestFiles`) fails closed - reads answer
  nonexistent, writes raise a named `SandboxDenied` - never falling back to
  the host cwd. A framework-returned `File` is a plain host object the
  bridge resolves two ways: `Policy.guestPath(Path)` reverse-maps a host
  path inside a mount with the canonical mount order (`/data/data` over
  `/data/user/0`, `/sdcard` over `/storage/emulated/0`), and an absolute
  guest spelling (e.g. `Environment.getExternalStorageDirectory()`'s
  `/storage/emulated/0`) is accepted when the Vfs maps it. Anything
  unmapped still fails closed.
- Real-path check: every bridge access calls `Policy.secureTarget`, which
  resolves the deepest existing component (and a final symlink, including a
  dangling one on writes) and requires it inside the mount's real root.
  A symlink/junction planted in a mounted folder therefore cannot escape;
  `..` filtering alone is not enough. The file-backed stream facade uses the
  same check, so `FileInputStream`/`FileOutputStream` cannot follow an
  escaping link either.
- Root = app data, not config: Windows `%LOCALAPPDATA%\Tartine`, macOS
  `~/Library/Application Support/Tartine`, Linux
  `$XDG_DATA_HOME/tartine` (default `~/.local/share/tartine`);
  `TARTINE_HOME` env or `tartine.home` property override everything. The
  host config file (`config.properties`, loaded by
  `tartine.config.HostConfig`) sits at this root too — host-only, never
  guest-mapped. Keys: `color.<name|id>` and `font.families` (see README).
- Guest mounts (longest prefix wins): `/data/data/<pkg>` and
  `/data/user/0/<pkg>` (+ `files|cache|databases|shared_prefs`) →
  `<root>/data/<pkg>`; `/data/app/<pkg>` → `<root>/apps/<pkg>`; `/data/local/tmp` → `<root>/tmp`. `/sdcard` mounts follow the tiers below.
  `/system`, `/proc`, `/dev`, … stay unmapped.
- Traversal (`..`) and Windows-unsafe segments denied at the seam
  (`VfsTest`).
- Shared storage, three tiers (user-approved 2026-10-19):
  1. Default private virtual card at `<root>/sdcard`, shared by all apps,
     seeded with standard folders.
  2. Opt-in user-mapped folders, each read-only or read-write, globally
     or per app.
  3. File pickers (`ACTION_OPEN_DOCUMENT*`) as desktop dialogs, grants
     stored per app (scoped-storage apps don't expect broad sdcard access).
  Whole-home mounting survives only as an explicit advanced option
  (read-only by default, with a warning).
  Seam rules: mounts containing Tartine's own root must exclude it; resolve
  symlinks/junctions and realpath-check inside the mount; refuse dangerous
  roots; enforce read-only flag; config via file with `TARTINE_SDCARD`/CLI
  override.

## Graphics and viewport ("windows") mapping

- Android path bottom-up: `Canvas` (Skia 2D) / GLES-via-EGL
  (`ANativeWindow`) / Vulkan → `Surface` (BufferQueue producer) →
  `SurfaceFlinger` (VSync compositor, HWC/OpenGL) → display.
  `WindowManager` owns Window/View lifecycle, z-order, transforms and hands
  layers to SurfaceFlinger; `SurfaceView` gets its own layer; `TextureView`
  composites inside app GLES.
- Desktop mapping: minimal WindowManager + SurfaceFlinger-lite; one Android
  Window/Surface maps to one desktop window; bridge BufferQueue/gralloc to
  desktop buffers; pace frames off desktop VSync (Choreographer equivalent).
- Backend: Skia via Skija (`io.github.humbleui:skija-*` 0.143.18) behind the
  `gfx-api`/`gfx-skija` seam (ADR-0007). `android.graphics.*` depends only on
  `gfx-api`; `gfx-skija` is the sole module importing `io.github.humbleui`
  and carries the platform natives. The host installs `SkijaBackend` once at
  boot and creates surfaces through `GfxBackend`, then blits the raster
  through LWJGL's GL context; no pure-GL drawing of UI content; LWJGL stays
  windowing + GL + the future GLES path. Threading: `HostDisplays` picks the
  display thread policy behind the `HostDisplay` interface. GLFW runs on one
  host UI thread — a dedicated `tartine-display` thread, or the process main
  thread on macOS via `-XstartOnFirstThread` — while guest code runs on its
  own main-looper thread (`tartine-guest` on macOS, the caller elsewhere) and
  posts finished frames through `HostDisplay.postFrame`.
- Events flow the other way: GLFW input, resize and focus callbacks publish
  `HostDisplay.Event`s on the display thread; `HostEventChannel` buffers
  until the guest registers a listener (so a close that races startup is not
  lost). The guest listener posts each event to its Looper `MessageQueue` and
  the render loop drains it on the looper thread; `Closed` ends the loop.
  `tartine.HostInput` translates keys, modifiers, buttons, scroll and cursor
  coordinates into Android `KeyEvent`/`MotionEvent`s and delivers them
  through `ViewRootImpl`, which runs the ordinary view-tree dispatch chain
  (ADR-0014). `postFrame` returns `false` once the window is closed.
- The guest window is a real framework root: the launcher runs the framework
  activity lifecycle (`performCreate`/`Start`/`Resume`), then the decor is
  attached to a `ViewRootImpl` with a `View.AttachInfo`
  (`dispatchAttachedToWindow`, `ViewTreeObserver` callbacks, layout request).
  The same root serves the whole activity task: a same-app `startActivity`
  swaps in the new activity's decor (ADR-0016), so the window, surface and
  input routing survive navigation. `Activity.getSystemService(WINDOW_SERVICE)`
  returns that activity window's manager; application panels are topmost decor
  children positioned with their `WindowManager.LayoutParams` gravity and x/y
  offsets. Compose popups consequently share the root's attachment, drawing,
  z-order and view-tree input rather than opening another desktop window.
  `ViewRootImpl.performTraversals` owns measure/layout/pre-draw/draw at the
  framebuffer size; the host render loop only decides when to call it
  (ADR-0014). Window focus/input arrive through the same root. Window insets
  are unmodelled: the request walks to the root and terminates there.
  Teardown pauses/stops/destroys every remaining activity, then detaches.
  `GuestThreads.shutdown` interrupts and briefly joins workers carrying the
  package's translated context classloader (or its guest facade), without
  touching other packages or host threads. The GUI CLI exits after this
  bounded cleanup even if an uncooperative non-daemon library worker remains.
- First bridge landed (`f4f113c`): the display uploads the first-draw raster
  (`GfxSurface.readPixels`) as a GL texture, letterboxes per VSync-paced swap.
  `RasterPresenter` mints the surface and binds it to a framework `Canvas`.
  `GlfwHostDisplay` now owns that loop (replacing the single-threaded
  `DesktopWindow`): the window stays hidden until the first posted frame,
  then shows and starts its timeout; `tartine.graphics.RenderLoop` ticks the
  guest side from `display.refresh_hz` (60 Hz by default), reads the drawn
  surface into one reused ARGB buffer and posts it as a `HostDisplay.Frame`;
  the display copies frames into pooled buffers, so the guest buffer is
  reusable once `postFrame` returns. A failed draw is logged and ends the
  loop (no partial raster posted) rather than retrying the same wedged
  traversal every VSync. When the window closes while the guest is still running, the
  macOS path signals close before joining the guest and bounds the join.
- Window viewport and density (ADR-0010): `HostDisplay.awaitMetrics()` reports
  the framebuffer size in pixels and the GLFW content scale before guest code
  launches (480x960 @ 1x when nothing is reported). `Main` writes them to
  `tartine.fw.DisplayConfig`; `Resources` builds `Configuration`
  (density/dp/orientation, `screenLayout` via AOSP's size thresholds) and
  `DisplayMetrics` from it. `GuestSurface` owns the replaceable
  surface+canvas pair, the guest looper queues `Resized`, and `RenderLoop`
  reallocates its readback buffer and forces a redraw when the target's size
  changes. A `DisplayConfig` revision refreshes each existing `Resources`'
  stable `Configuration`/`DisplayMetrics` objects in place; `Main.resizeGuest`
  dispatches activity/view `onConfigurationChanged` and requests a traversal,
  while `View.sizeChange` invalidates background/foreground drawable bounds.
  Landscape means physical framebuffer width > height. Qualifier resource-set
  selection and manifest-driven activity recreation await the general loader.
- Window icon landed: `tartine.apk.AppIcon` resolves
  `android:icon`/`roundIcon` through `ResourceTable` and renders 16/32/48
  RGBA buffers; `<adaptive-icon>`/`<vector>` convert to SVG via jsvg;
  unconverted or missing sources log an `icon:` gap, then
  `tartine.graphics.FallbackWindowIcon` loads Tartine's bundled
  `docs/assets/icon.png` (classpath copy) so the window never falls back to
  a generic OS icon.

## Installation, daemon, IPC (design notes)

- One host JVM per guest app; app processes start on demand.
- Landed (ADR-0017): the whole-dex translation cache under
  `<root>/installations/<pkg>/` (`classes.jar` + `install.properties`) is what
  `run`/`gui` install on first use; classes the sandbox refuses stay out of
  the JAR and keep the lazy translation path.
- Landed (ADR-0018): `tartine.apk.ApkSignature` verifies every install with
  `apksig` (v1/v2/v3/v3.1), and `install.properties` records the signer
  certificate SHA-256 as `signer.sha256`. An update signed by a different
  key, or an unsigned/tampered APK, aborts the launch rather than falling
  back to lazy translation.
- Next: unpack into `<root>/apps/<pkg>`, record metadata in a package
  database (`versionCode`, signing certificate).
- Updates: `versionCode` must increase and signing certificate must match
  (the digest pin is landed; v3 cert-lineage rotation still needs explicit
  support).
- Daemon: per-user unprivileged background process owning install state
  and launch decisions; IPC over Unix-domain sockets (JDK 16+ AF_UNIX,
  Windows 10+); shortcuts point at it; AppCDS archives per app at install;
  Binder-style `Parcel` seam in-process first, then cross-JVM over the
  daemon socket.
- Scope cap (document in README): pure-DEX apps only — ARM `.so` (Bionic)
  can't load on desktop JVMs.

## References (read-only)

- AOSP layoutlib (native text/gfx), Robolectric shadow patterns (Loopers,
  system services), Paparazzi as possible golden-frame oracle in a separate
  dev-time module.
- Local source refs under `%LOCALAPPDATA%\Temp\opencode\refs\` (gitignored):
  `androidx\`, `aosp-frameworks-base\`. Shallow blobless `--sparse`
  clones; re-clone if purged.

## Deferred housekeeping (tracked, in order)

Carried from the 2026-10 audits; do later:

- Remove runtime dependency on a local Android SDK (done 2026-10-29: SDK
  tooling moved to the dev-time `fw-tools` module; `android.jar` is a
  regeneration input only — see ADR-0008 and the "APK to execution pipeline"
  section).
- Decouple Skija from `android.*` (done 2026-10-29: `gfx-api`/`gfx-skija`
  seam, host-installed backend, ArchUnit guard; see ADR-0007).
- Adopt import convention (done 2026-10-30): simple names + imports, with a
  fully-qualified name kept only where a simple-name clash makes an import
  impossible. The clash-aware `tartine.sdk.Imports` pass runs inside
  `SkeletonGen` and over the committed sources via `fwShorten` (idempotent).
- Move generator (`SkeletonGen`, `Sdk`, `FwIndex`, `FwIndexLoader`) out of the
  runtime source set into a tools module (done 2026-10-29: `fw-tools`).
- Split `tartine.fw` across modules (done 2026-10-30): the runtime
  `tartine.fw` (system color/resource tables) lives only in `framework`;
  the dev-time SDK tooling moved to `tartine.sdk` in `fw-tools`.
- Add tests inside `framework/` (done 2026-10-29: 86 native-free tests in
  `framework/src/test/java/`; root `test` depends on `:framework:test`).
- Split `Interpreter.java` and move to a pre-resolved IR: moot — the
  interpreter was removed 2026-10-29 (ADR-0008). Its successor work lives in
  the translation path (below).
- Translation still has its own work: internal IR (done 2026-10-31: typed
  `Insn.Ref` values — method/field/type/string — plus payload indices, so the
  writer never re-parses reference text); resolving references at translation
  time (done 2026-10-31: `ReferenceResolver` walks guest dex then host
  reflection, retargets fields to their declaring class and feeds the `refs`
  census that reports unresolved references up front); lazy per-class
  translation (maybe, for very large multi-dex apps); caching translated
  output (even more relevant — keyed by APK hash + translator version +
  framework version; deferred until the installation process).
- Split `AGENTS.md` into further ADRs as needed.
- Move root `icon.png`/`icon.svg`/`logo.png` to `docs/assets/` (done 2026-10-30; see task 9).
- Scheme: Theme sync (host light/dark → guest `Configuration.uiMode`) (done
  2026-10-31: `theme.mode=auto|light|dark`; `tartine.config.SystemTheme`
  probes Windows/macOS/Linux and `tartine.fw.ThemeMode` carries the result
  into `Resources`).
