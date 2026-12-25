package cc.polyfrost.oneconfig.config.core;

import org.polyfrost.compose.render.PolyColor;

import java.awt.Color;
import java.util.Arrays;

public final class OneColor {
    private final short[] hsba;
    // not in config files, so missing after loading one
    private transient Integer argb;
    // length of a chroma cycle in milliseconds, or -1 for a static color
    private final int dataBit;

    private OneColor(Integer argb, short[] hsba, int dataBit) {
        this.argb = argb;
        this.hsba = hsba;
        this.dataBit = dataBit;
    }

    public OneColor(int argb) {
        this(argb, toHsba(argb), -1);
    }

    public OneColor(int r, int g, int b, int a) {
        this(((a & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF));
    }

    public OneColor(int r, int g, int b) {
        this(r, g, b, 255);
    }

    public OneColor(Color color) {
        this(color.getRGB());
    }

    public OneColor(String hex) {
        this(parseHex(hex.replace("#", "")));
    }

    public OneColor(int saturation, int brightness, int alpha, float chromaSpeed) {
        this(0, saturation, brightness, alpha, ((int) Math.clamp(chromaSpeed, 1f, 30f)) * 1000);
    }

    public OneColor(int hue, int saturation, int brightness, int alpha, int chromaSpeed) {
        this(toArgb(hue / 360f, saturation, brightness, alpha),
                new short[]{(short) hue, (short) saturation, (short) brightness, (short) alpha}, chromaSpeed == 0 ? -1 : chromaSpeed);
    }

    public static OneColor forgecompat$of(PolyColor color) {
        int argb = color.getRawArgb();
        int cycle = (int) Math.clamp(Math.round(PolyColor.CHROMA_CYCLE_SECONDS / color.getChromaSpeed()), 1L, 30L) * 1000;
        return new OneColor(argb, toHsba(argb), color.getChroma() ? cycle : -1);
    }

    public PolyColor forgecompat$toPolyColor() {
        if (dataBit == -1) return new PolyColor(getRGB());
        return new PolyColor(argb == null ? getRGB() : argb, true, (float) (PolyColor.CHROMA_CYCLE_SECONDS * 1000 / dataBit));
    }

    private static short[] toHsba(int argb) {
        float[] hsb = Color.RGBtoHSB(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, null);
        return new short[]{(short) (hsb[0] * 360), (short) (hsb[1] * 100), (short) (hsb[2] * 100), (short) (argb >>> 24)};
    }

    private static int toArgb(float hue, int saturation, int brightness, int alpha) {
        return (Color.HSBtoRGB(hue, saturation / 100f, brightness / 100f) & 0xFFFFFF) | (alpha << 24);
    }

    // RRGGBBAA, or without the alpha, which OneConfig v0 then sets to 0, or the RGB and G shorthands
    private static int parseHex(String hex) {
        int alpha = hex.length() == 8 ? Integer.parseInt(hex.substring(6), 16) : 0;
        String rgb = hex.length() > 6 ? hex.substring(0, 6) : hex;
        if (rgb.length() == 3) rgb = rgb.replaceAll("(.)", "$1$1");
        else if (rgb.length() == 1) rgb = rgb.repeat(6);
        else if (rgb.length() == 2 && rgb.charAt(0) == rgb.charAt(1)) rgb = rgb.repeat(3);
        return Integer.parseInt((rgb + "000000").substring(0, 6), 16) | (alpha << 24);
    }

    public int getRGB() {
        if (dataBit == -1) {
            if (argb == null) argb = toArgb(hsba[0] / 360f, hsba[1], hsba[2], hsba[3]);
            return argb;
        }
        return toArgb(System.currentTimeMillis() % dataBit / (float) dataBit, hsba[1], hsba[2], hsba[3]);
    }

    public int getRed() {
        return getRGB() >> 16 & 0xFF;
    }

    public int getGreen() {
        return getRGB() >> 8 & 0xFF;
    }

    public int getBlue() {
        return getRGB() & 0xFF;
    }

    public int getAlpha() {
        return hsba[3];
    }

    public int getDataBit() {
        return dataBit == -1 ? -1 : dataBit / 1000;
    }

    public Color toJavaColor() {
        return new Color(getRGB(), true);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof OneColor color && Arrays.equals(hsba, color.hsba) && getDataBit() == color.getDataBit();
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(hsba) * 31 + getDataBit();
    }
}
