# Functional behavior specification

This specification describes the externally observable behavior that this
project reimplements. It was written from observation of a pre-existing
module's behavior; the implementation in this repository was written from
this specification, without using that module's source code. Identifiers
belonging to the target application and to the libxposed framework are
retained only where interoperability requires them.

## Purpose

On a device running a Pixel OS custom ROM, Google's
cinematic wallpaper generation in `com.google.android.apps.magicportrait`
cannot correctly use the GPU path, and the application's own CPU fallback
does not take effect. This module forces generation onto the CPU path.

## Required behavior

1. The module is a libxposed module (API 101) with a static scope limited
   to `com.google.android.apps.magicportrait`. It has no user interface and
   requests no Android permissions.
2. When a package becomes ready, the module activates only if all of the
   following hold:
   - it is the first package in the process;
   - the package name is `com.google.android.apps.magicportrait`.

   There is deliberately no SoC/hardware or Android-version restriction:
   the original module limited itself to Qualcomm (`qcom`) devices on SDK
   37, but any hardware whose GPU path is broken under a Pixel OS custom
   ROM benefits from the fallback. (minSdk 26 is the libxposed API floor.)
   Otherwise it does nothing.
3. On activation, the module hooks the target method
   `GenerateEffectNativeWrapper.generateCinematicEffect(request, string,
   boolean, boolean)` in the target application's class loader, and asks
   the framework to deoptimize the caller
   `CinematicAssetGenerator$generate$2.invokeSuspend(object)` so the hook
   cannot be bypassed by inlining.
4. Interception rule: if either boolean argument is `true`, the original
   method is invoked with both boolean arguments replaced by `false`
   (selecting the CPU path) and the other arguments unchanged. If both
   are already `false`, the call proceeds unmodified.
5. If hook installation fails for any reason (for example, the target
   application renamed its classes), the module logs a warning and leaves
   the target application running normally.
6. The module performs no network access, no file I/O, and no data
   collection.
