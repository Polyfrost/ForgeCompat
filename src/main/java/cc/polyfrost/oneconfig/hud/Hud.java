package cc.polyfrost.oneconfig.hud;

import cc.polyfrost.oneconfig.config.Config;
import cc.polyfrost.oneconfig.config.annotations.Switch;
import cc.polyfrost.oneconfig.libs.universal.UMatrixStack;
import cc.polyfrost.oneconfig.libs.universal.UScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;

public abstract class Hud {
    protected boolean enabled;
    public Position position;
    protected float scale;
    public int positionAlignment;
    private transient Config config;
    @Switch(name = "Show in Chat")
    public boolean showInChat = true;
    @Switch(name = "Show in F3 (Debug)")
    public boolean showInDebug;
    @Switch(name = "Show in GUIs")
    public boolean showInGuis = true;

    @SuppressWarnings("this-escape") // OneConfig v0 measures the HUD in its constructor too
    public Hud(boolean enabled, float x, float y, int positionAlignment, float scale) {
        this.enabled = enabled;
        this.scale = scale;
        this.positionAlignment = positionAlignment;
        position = new Position(this, x, y, getWidth(scale, true), getHeight(scale, true));
    }

    public Hud(boolean enabled, float x, float y, float scale) {
        this(enabled, x, y, 0, scale);
    }

    public Hud(boolean enabled, float x, float y) {
        this(enabled, x, y, 1);
    }

    public Hud(boolean enabled) {
        this(enabled, 0, 0, 1);
    }

    public Hud() {
        this(false, 0, 0, 1);
    }

    protected abstract void draw(UMatrixStack matrices, float x, float y, float scale, boolean example);

    protected abstract float getWidth(float scale, boolean example);

    protected abstract float getHeight(float scale, boolean example);

    protected void preRender(boolean example) {
    }

    public void drawAll(UMatrixStack matrices, boolean example) {
        if (!example && !shouldShow()) return;
        preRender(example);
        position.setSize(getWidth(scale, example), getHeight(scale, example));
        draw(matrices, position.getX(), position.getY(), scale, example);
    }

    protected boolean shouldShow() {
        if (!showInGuis && UScreen.getCurrentScreen() != null) return false;
        if (!showInChat && UScreen.getCurrentScreen() instanceof ChatScreen) return false;
        return showInDebug || !Minecraft.getInstance().options.debugEnabled;
    }

    public boolean isEnabled() {
        return enabled && (config == null || config.enabled);
    }

    public void setConfig(Config config) {
        this.config = config;
    }

    public float getScale() {
        return scale;
    }

    public void setScale(float scale, boolean example) {
        this.scale = scale;
        position.updateSizePosition(getWidth(scale, example), getHeight(scale, example));
    }
}
