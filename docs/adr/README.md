# Architecture Decision Records

Format: [Michael Nygard's ADR template](https://cognitect.com/blog/2011/11/15/documenting-architecture-decisions), accepted/record.

1. [ADR-0001 — Virtual machine strategy: interpreter-first](0001-vm-strategy.md)
2. [ADR-0002 — Android framework as real Java classes, not stubs-only builtins](0002-framework-in-java.md)
3. [ADR-0003 — Virtual filesystem and storage tiers](0003-vfs-storage.md)
4. [ADR-0004 — Graphics backend: Skia (Skija) on LWJGL](0004-graphics-backend.md)
5. [ADR-0005 — Shared sdcard: private virtual card by default](0005-sdcard-tiers.md)
6. [ADR-0006 — Translation path becomes the primary run/gui](0006-translation-default.md)
7. [ADR-0007 — Renderer seam: gfx-api, gfx-skija, host-installed backend](0007-gfx-backend-seam.md)
8. [ADR-0008 — Remove the interpreter, keep translation as the only VM](0008-interpreter-removal.md)
9. [ADR-0009 — Guest sandbox: restricted classloader plus translation-time File bridge](0009-guest-sandbox.md)
10. [ADR-0010 — Host window viewport and guest density](0010-host-window-viewport.md)
11. [ADR-0011 — Logging through java.util.logging and android.util.Log](0011-logging-jul-and-logcat.md)
12. [ADR-0012 - Wine trust model: run apps you trust, not a security boundary](0012-trust-model.md)
13. [ADR-0013 - Permission/consent layer with desktop prompts](0013-permission-consent.md)
14. [ADR-0014 - View attach, lifecycle and input dispatch path](0014-view-attach-lifecycle-input.md)
15. [ADR-0015 - Compiled resources and XML layout inflation](0015-compiled-resources-and-layout-inflation.md)
16. [ADR-0016 - Same-app activity switching in the one host window](0016-activity-stack-single-window.md)
17. [ADR-0017 - Installed whole-app translation cache](0017-installed-translation-cache.md)
18. [ADR-0018 - APK signature verification and signer pinning at install](0018-apk-signature-verification.md)
19. [ADR-0019 - Compiled AOSP framework resource archive and host](0019-compiled-framework-resources.md)
20. [ADR-0020 - Typeface families and bundled font resources](0020-typeface-families-and-fonts.md)