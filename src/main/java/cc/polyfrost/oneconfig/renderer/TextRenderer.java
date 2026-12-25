package cc.polyfrost.oneconfig.renderer;

import cc.polyfrost.oneconfig.platform.Platform;
import com.mojang.blaze3d.platform.GlStateManager;

import java.util.regex.Pattern;

public class TextRenderer {
    private static final Pattern COLOR_CODE = Pattern.compile("(?i)§[0-9a-f]");

    public static int drawBorderedText(String text, float x, float y, int color, int opacity) {
        String plain = COLOR_CODE.matcher(text).replaceAll("§r");
        int width = 0;
        if (opacity / 4 > 3) {
            for (int xOff = -2; xOff <= 2; xOff++) {
                for (int yOff = -2; yOff <= 2; yOff++) {
                    if (xOff * xOff == yOff * yOff) continue;
                    width += (int) Platform.getGLPlatform().drawText(plain, xOff / 2f + x, yOff / 2f + y, (opacity / 4) << 24, false);
                }
            }
        }
        return width + (int) Platform.getGLPlatform().drawText(text, x, y, color, false);
    }

    public static float getStringWidth(String text) {
        return Platform.getGLPlatform().getStringWidth(text);
    }

    public static void drawScaledString(String text, float x, float y, int color, TextType type, float scale) {
        GlStateManager.pushMatrix();
        GlStateManager.scalef(scale, scale, 1f);
        if (type == TextType.FULL) drawBorderedText(text, x / scale, y / scale, color, 255);
        else Platform.getGLPlatform().drawText(text, x / scale, y / scale, color, type == TextType.SHADOW);
        GlStateManager.popMatrix();
    }

    public enum TextType {
        NONE,
        SHADOW,
        FULL;

        public static TextType toType(int type) {
            return values()[type];
        }
    }
}
