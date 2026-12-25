package cc.polyfrost.oneconfig.libs.universal;

import net.minecraft.util.Mth;

public final class UMath {
    private UMath() {
    }

    public static double wrapAngleTo180(double angle) {
        return Mth.wrapDegrees(angle);
    }
}
