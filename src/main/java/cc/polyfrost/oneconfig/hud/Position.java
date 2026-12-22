package cc.polyfrost.oneconfig.hud;

import cc.polyfrost.oneconfig.libs.universal.UResolution;

public class Position {
    public AnchorPosition anchor;
    private final Hud hud;
    private float x;
    private float y;
    private float width;
    private float height;

    @SuppressWarnings("this-escape") // the setters only use fields that are already assigned
    public Position(Hud hud, float x, float y, float width, float height) {
        this.hud = hud;
        setSize(width, height);
        setPosition(x, y, 1920, 1080);
    }

    public void setPosition(float x, float y, float screenWidth, float screenHeight) {
        int row = third(y, height, screenHeight);
        int column = hud.positionAlignment == 0 ? third(x, width, screenWidth) : hud.positionAlignment - 1;
        anchor = AnchorPosition.values()[row * 3 + column];
        this.x = x - (screenWidth - width) * anchor.x;
        this.y = y - (screenHeight - height) * anchor.y;
    }

    // which third of the screen the HUD touches, preferring the outer ones
    private static int third(float start, float size, float screen) {
        if (start <= screen / 3f) return 0;
        return start + size >= screen / 3f * 2f ? 2 : 1;
    }

    public void setPosition(float x, float y) {
        setPosition(x, y, UResolution.getScaledWidth(), UResolution.getScaledHeight());
    }

    public void setSize(float width, float height) {
        this.width = width;
        this.height = height;
    }

    public void updateSizePosition(float width, float height) {
        float x = getX();
        float y = getY();
        setSize(width, height);
        setPosition(x, y);
    }

    public float getX() {
        return x + (UResolution.getScaledWidth() - width) * anchor.x;
    }

    public float getY() {
        return y + (UResolution.getScaledHeight() - height) * anchor.y;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public enum AnchorPosition {
        TOP_LEFT(0f, 0f),
        TOP_CENTER(0.5f, 0f),
        TOP_RIGHT(1f, 0f),
        MIDDLE_LEFT(0f, 0.5f),
        MIDDLE_CENTER(0.5f, 0.5f),
        MIDDLE_RIGHT(1f, 0.5f),
        BOTTOM_LEFT(0f, 1f),
        BOTTOM_CENTER(0.5f, 1f),
        BOTTOM_RIGHT(1f, 1f);

        public final float x;
        public final float y;

        AnchorPosition(float x, float y) {
            this.x = x;
            this.y = y;
        }
    }
}
