package io.github.cch0928.cinematiccpufix;

import android.os.Build;
import android.util.Log;

import java.lang.reflect.Method;

import io.github.libxposed.api.XposedModule;

/**
 * Forces Google's cinematic wallpaper generation onto the CPU path.
 *
 * <p>On devices running a Pixel OS custom ROM, the cinematic
 * wallpaper feature in {@code com.google.android.apps.magicportrait} tries
 * to generate effects on the GPU and fails, while the app's built-in CPU
 * fallback never engages. This module intercepts the generation entry
 * point and clears the two hardware-acceleration flags so the native code
 * falls back to the CPU.
 *
 * <p>Independent reimplementation written from the functional behavior
 * specification in {@code docs/BEHAVIOR.md}.
 */
public final class CpuFallbackModule extends XposedModule {

    private static final String TAG = "CinematicCpuFix";

    /** The only package this module ever acts on. */
    private static final String TARGET_PACKAGE = "com.google.android.apps.magicportrait";

    /** Generation entry point inside the target app. */
    private static final String WRAPPER_CLASS =
            "com.google.android.apps.magicportrait.generateeffect.GenerateEffectNativeWrapper";
    private static final String REQUEST_CLASS =
            "com.google.researchvision.imagetoparallax.MobileProto$EffectGenerationRequest";
    private static final String GENERATE_METHOD = "generateCinematicEffect";

    /** Caller that must not inline the hooked method. */
    private static final String CALLER_CLASS =
            "com.google.android.apps.magicportrait.generateeffect.cinematic"
                    + ".CinematicAssetGenerator$generate$2";
    private static final String CALLER_METHOD = "invokeSuspend";

    /** Android 17, the only release this workaround is meant for. */
    private static final int SUPPORTED_SDK = 37;

    @Override
    public void onPackageReady(PackageReadyParam param) {
        if (!param.isFirstPackage()) {
            return;
        }
        if (!TARGET_PACKAGE.equals(param.getPackageName())) {
            return;
        }
        if (!isSupportedDevice()) {
            return;
        }
        try {
            installHook(param.getClassLoader());
            log(Log.INFO, TAG, "CPU fallback hook installed for cinematic generation");
        } catch (Throwable failure) {
            // A renamed class or changed signature in a future version of the
            // target app must never take the app down with it.
            log(Log.WARN, TAG, "Could not install CPU fallback hook; leaving app untouched",
                    failure);
        }
    }

    private static boolean isSupportedDevice() {
        // No SoC restriction: any hardware whose GPU path is broken under a
        // Pixel OS custom ROM benefits from the CPU fallback. The SDK check
        // stays because the workaround targets the Android 17 build of the
        // target app.
        return Build.VERSION.SDK_INT == SUPPORTED_SDK;
    }

    private void installHook(ClassLoader classLoader) throws ReflectiveOperationException {
        Class<?> wrapper = Class.forName(WRAPPER_CLASS, false, classLoader);
        Class<?> request = Class.forName(REQUEST_CLASS, false, classLoader);
        Method generate = wrapper.getDeclaredMethod(
                GENERATE_METHOD, request, String.class, boolean.class, boolean.class);

        hook(generate).intercept(this::forceCpuPath);

        Class<?> caller = Class.forName(CALLER_CLASS, false, classLoader);
        deoptimize(caller.getDeclaredMethod(CALLER_METHOD, Object.class));
    }

    /**
     * If either hardware-acceleration flag is set, rerun the call with both
     * flags cleared so generation happens on the CPU. Calls that already
     * request the CPU path pass through unchanged.
     */
    private Object forceCpuPath(Chain chain) throws Throwable {
        boolean firstFlag = Boolean.TRUE.equals(chain.getArg(2));
        boolean secondFlag = Boolean.TRUE.equals(chain.getArg(3));
        if (!firstFlag && !secondFlag) {
            return chain.proceed();
        }
        log(Log.INFO, TAG, "Redirecting cinematic generation to the CPU path");
        return chain.proceed(new Object[]{
                chain.getArg(0),
                chain.getArg(1),
                Boolean.FALSE,
                Boolean.FALSE,
        });
    }
}
