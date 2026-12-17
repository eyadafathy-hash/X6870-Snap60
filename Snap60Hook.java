package dev.x6870.snap60;

import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CaptureRequest;
import android.util.Range;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class Snap60Hook implements IXposedHookLoadPackage {
    private static final String TARGET = "com.snapchat.android";
    private static final String TAG = "X6870-Snap60";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!TARGET.equals(lpparam.packageName)) return;

        XposedBridge.log(TAG + ": loaded in Snapchat; experimental Camera2 hook active");

        // Make Snapchat see a 60 FPS AE range in CameraCharacteristics.
        // This does NOT add real sensor/ISP capability; it only changes app-visible metadata.
        try {
            XposedBridge.hookAllMethods(CameraCharacteristics.class, "get",
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        Object key = param.args[0];
                        if (key != CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES) return;

                        Object result = param.getResult();
                        if (!(result instanceof Range[])) return;

                        Range<Integer>[] oldRanges = (Range<Integer>[]) result;
                        boolean already60 = false;
                        for (Range<Integer> r : oldRanges) {
                            if (r != null && r.getUpper() >= 60) already60 = true;
                        }
                        if (already60) return;

                        List<Range<Integer>> ranges = new ArrayList<>(Arrays.asList(oldRanges));
                        ranges.add(new Range<>(60, 60));
                        param.setResult(ranges.toArray(new Range[0]));
                        XposedBridge.log(TAG + ": exposed synthetic [60,60] AE range");
                    }
                });
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": characteristics hook failed: " + t);
        }

        // Rewrite Snapchat's explicit [30,30] request to [60,60].
        // The camera HAL may reject/ignore it because the stock Camera2 metadata
        // on this device reports a standard AE range ceiling of 30.
        try {
            XposedBridge.hookAllMethods(CaptureRequest.Builder.class, "set",
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (param.args == null || param.args.length != 2) return;
                        if (param.args[0] != CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE) return;

                        Object value = param.args[1];
                        if (!(value instanceof Range)) return;

                        Range<?> range = (Range<?>) value;
                        if (Integer.valueOf(30).equals(range.getLower())
                                && Integer.valueOf(30).equals(range.getUpper())) {
                            param.args[1] = new Range<>(60, 60);
                            XposedBridge.log(TAG + ": rewrote Snapchat AE FPS [30,30] -> [60,60]");
                        }
                    }
                });
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": request hook failed: " + t);
        }
    }
}
