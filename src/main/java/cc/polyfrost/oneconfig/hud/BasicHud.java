package cc.polyfrost.oneconfig.hud;

import cc.polyfrost.oneconfig.config.core.OneColor;
import cc.polyfrost.oneconfig.libs.universal.UMatrixStack;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;
import org.lwjgl.opengl.GL11;

public abstract class BasicHud extends Hud {
    private static final int CORNER_STEPS = 8;

    protected boolean background;
    protected boolean rounded;
    protected boolean border;
    protected OneColor bgColor;
    protected OneColor borderColor;
    protected float cornerRadius;
    protected float borderSize;
    protected float paddingX;
    protected float paddingY;

    @SuppressWarnings("this-escape") // OneConfig v0 measures the HUD in its constructor too
    public BasicHud(boolean enabled, float x, float y, float scale, boolean background, boolean rounded, float cornerRadius, float paddingX, float paddingY, OneColor bgColor, boolean border, float borderSize, OneColor borderColor) {
        super(enabled, x, y, scale);
        this.background = background;
        this.rounded = rounded;
        this.cornerRadius = cornerRadius;
        this.paddingX = paddingX;
        this.paddingY = paddingY;
        this.bgColor = bgColor;
        this.border = border;
        this.borderSize = borderSize;
        this.borderColor = borderColor;
        position.setSize(getWidth(scale, true) + paddingX * scale * 2f, getHeight(scale, true) + paddingY * scale * 2f);
    }

    public BasicHud(boolean enabled, float x, float y, float scale) {
        this(enabled, x, y, scale, true, false, 2, 5, 5, new OneColor(0, 0, 0, 120), false, 2, new OneColor(0, 0, 0));
    }

    public BasicHud(boolean enabled, float x, float y) {
        this(enabled, x, y, 1);
    }

    public BasicHud(boolean enabled) {
        this(enabled, 0, 0, 1);
    }

    public BasicHud() {
        this(false, 0, 0, 1);
    }

    @Override
    public void drawAll(UMatrixStack matrices, boolean example) {
        if (!example && !shouldShow()) return;
        preRender(example);
        position.setSize(getWidth(scale, example) + paddingX * scale * 2f, getHeight(scale, example) + paddingY * scale * 2f);
        float x = position.getX();
        float y = position.getY();
        if (shouldDrawBackground() && background) drawBackground(x, y, position.getWidth(), position.getHeight(), scale);
        draw(matrices, x + paddingX * scale, y + paddingY * scale, scale, example);
    }

    @Override
    public void setScale(float scale, boolean example) {
        this.scale = scale;
        position.updateSizePosition(getWidth(scale, example) + paddingX * scale * 2f, getHeight(scale, example) + paddingY * scale * 2f);
    }

    protected boolean shouldDrawBackground() {
        return true;
    }

    protected void drawBackground(float x, float y, float width, float height, float scale) {
        float radius = rounded ? cornerRadius * scale : 0f;
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.disableTexture();
        GlStateManager.disableCull();
        drawRing(x, y, width, height, radius, Math.min(width, height) / 2f, bgColor.getRGB());
        if (border) {
            float size = borderSize * scale;
            drawRing(x - size, y - size, width + size * 2f, height + size * 2f, rounded ? radius + size : 0f, size, borderColor.getRGB());
        }
        GlStateManager.enableCull();
        GlStateManager.enableTexture();
    }

    // a rectangle outline of the given thickness, which fills the rectangle once it reaches the middle
    private static void drawRing(float x, float y, float width, float height, float radius, float thickness, int color) {
        BufferBuilder buffer = Tesselator.getInstance().getBuffer();
        buffer.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        radius = Math.min(radius, Math.min(width, height) / 2f);
        float innerRadius = Math.max(0f, radius - thickness);
        float inset = Math.max(radius, thickness);
        for (int i = 0; i <= 4 * (CORNER_STEPS + 1); i++) {
            int corner = i / (CORNER_STEPS + 1) % 4;
            boolean right = corner == 0 || corner == 3;
            boolean bottom = corner < 2;
            double angle = Math.PI / 2 * (corner + i % (CORNER_STEPS + 1) / (double) CORNER_STEPS);
            vertex(buffer, right ? x + width - radius : x + radius, bottom ? y + height - radius : y + radius, radius, angle, color);
            vertex(buffer, right ? x + width - inset : x + inset, bottom ? y + height - inset : y + inset, innerRadius, angle, color);
        }
        Tesselator.getInstance().end();
    }

    private static void vertex(BufferBuilder buffer, float centerX, float centerY, float radius, double angle, int color) {
        buffer.vertex(centerX + Math.cos(angle) * radius, centerY + Math.sin(angle) * radius, 0)
                .color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >>> 24).nextVertex();
    }
}
