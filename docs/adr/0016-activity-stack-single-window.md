# ADR-0016: Same-app activity switching in the one host window

- **Status**: Accepted
- **Date**: 2026-12-01

## Context

Until now a run launched exactly one activity: `Main.txLaunch` instantiated the
manifest's launcher, `txGuiRun` drove it to RESUMED and attached its decor to
the single `ViewRootImpl`. Any guest `startActivity` was a logged no-op, so an
app's own navigation (the debug console behind MainActivity's FAB in the probe
APK) could not be followed, and `Activity.finish()` only set a flag.

Two constraints shape the design. The desktop has exactly one GL window per
run, and the framework module cannot own host objects (class loading, the
surface, the render loop). The permission layer already shows the split that
works here: a framework-side table configured by the host, plus a host-side
seam for the parts that need the desktop.

## Decision

**Framework side — `tartine.fw.ActivityTaskManager`.** Like
`PermissionManager`, it is a static per-app table installed before guest code
runs: the manifest's `<activity>`/`<activity-alias>` declarations (qualified
class name, alias target, theme) and their intent filters. It resolves an
`Intent` — explicit `ComponentName` first, then package-restricted implicit
matching on action, categories and data scheme — and answers the declaration's
theme (activity, then alias target, then application). `Context.startActivity`
resolves through it and hands the launch to the installed `Host`;
`Activity.finish()` calls the same host back. With no table or no host the
launch stays the historical logged no-op, so headless framework tests are
unchanged. Only same-app targets resolve: external components and unmatched
implicit intents are ignored with a log rather than crossing the single-app
window boundary.

**Host side — `tartine.GuestActivities`.** The desktop's activity task: a stack
of running activities, their lifecycle transitions, and the one
`ViewRootImpl` they all share. It loads the resolved class through the guest
`TranslatedLoader`, seeds the manifest theme and the launch `Intent`, and runs
the ordinary framework lifecycle. Launching pauses the current top,
creates/starts/resumes the newcomer, stops the predecessor, then swaps the
decor with `ViewRootImpl.setView`, which detaches the old decor and attaches
the new one. Finishing the top destroys it and resumes the next activity on
the same root; an empty stack closes the window through a host callback.
Starts and finishes requested from inside a lifecycle callback join a FIFO
lifecycle queue, so the current create/start/resume transaction finishes
before a nested navigation can destroy or replace its activity.

**One window, always.** The GLFW window, the `ViewRootImpl`, the
`GuestSurface` and the input routing are created once per run and survive
every activity switch; only the decor changes. Resize and host events follow
the currently resumed activity (`GuestActivities.current()`), so a rotation
after a switch still reaches the right `Resources` and decor. The activity's
`WindowManager` represents application panels as topmost decor children and
lays them out with their window gravity and x/y offsets. Compose popup menus
therefore retain their z-order, attachment and ordinary view input dispatch
without creating desktop windows or additional GL surfaces.

**Minimal `Intent`.** The fields and methods navigation actually uses:
action, data URI + scheme, type, flags, package, component, categories, the
common extras (`Bundle`-backed scalars, arrays, `Parcelable`, `Serializable`),
copy/clone, `filterEquals`, `resolveActivity` and `toString`. Parcel
serialisation, `ClipData` migration beyond the existing chooser path, intent
URI parsing and selectors stay named gaps.

## Consequences

- Real in-app navigation works, including the FAB → Debug Console flow and
  the console's toolbar X (`finish()`), without opening a second window or
  rebuilding the GL surface.
- Lifecycle fidelity is deliberately partial: no `onRestart` split (a
  returning activity gets `performStart`/`performResume`), no saved-instance
  state across switches, no `startActivityForResult`, no launch modes/tasks,
  and each activity still lazily creates its own `Application` placeholder.
- A failed launch (guest gap in the new activity's `onCreate`) destroys the
  newcomer and resumes the predecessor instead of stranding a blank window.
- Launching an activity whose view classes are not yet translated is slow on
  first navigation (lazy translation on the guest main thread); that is a
  translation-cache concern, not a windowing one.
