package cc.polyfrost.oneconfig.libs.universal;

import com.mojang.blaze3d.platform.GlStateManager;

public class UGraphics {
    public static void color4f(float red, float green, float blue, float alpha) {
        GlStateManager.color4f(red, green, blue, alpha);
    }

    public static void disableLighting() {
        GlStateManager.disableLighting();
    }

    public static class GL {
        public static void pushMatrix() {
            GlStateManager.pushMatrix();
        }

        public static void popMatrix() {
            GlStateManager.popMatrix();
        }

        public static void translate(float x, float y, float z) {
            GlStateManager.translatef(x, y, z);
        }

        public static void scale(float x, float y, float z) {
            GlStateManager.scalef(x, y, z);
        }
    }
}
