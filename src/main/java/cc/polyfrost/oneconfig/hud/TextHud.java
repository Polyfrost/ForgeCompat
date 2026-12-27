package cc.polyfrost.oneconfig.hud;

import cc.polyfrost.oneconfig.config.annotations.Color;
import cc.polyfrost.oneconfig.config.annotations.Dropdown;
import cc.polyfrost.oneconfig.config.core.OneColor;
import cc.polyfrost.oneconfig.events.EventManager;
import cc.polyfrost.oneconfig.events.event.Stage;
import cc.polyfrost.oneconfig.events.event.TickEvent;
import cc.polyfrost.oneconfig.libs.eventbus.Subscribe;
import cc.polyfrost.oneconfig.libs.universal.UMatrixStack;
import cc.polyfrost.oneconfig.renderer.TextRenderer;
import cc.polyfrost.oneconfig.renderer.TextRenderer.TextType;
import org.polyfrost.forgecompat.LegacyOneConfig;

import java.util.ArrayList;
import java.util.List;

public abstract class TextHud extends BasicHud {
    protected transient List<String> lines = new ArrayList<>();
    @Color(name = "Text Color")
    protected OneColor color = new OneColor(255, 255, 255);
    @Dropdown(name = "Text Type", options = {"No Shadow", "Shadow", "Full Shadow"})
    protected int textType;

    public TextHud(boolean enabled, float x, float y, float scale, boolean background, boolean rounded, float cornerRadius, float paddingX, float paddingY, OneColor bgColor, boolean border, float borderSize, OneColor borderColor) {
        super(enabled, x, y, scale, background, rounded, cornerRadius, paddingX, paddingY, bgColor, border, borderSize, borderColor);
        EventManager.INSTANCE.register(new TickHandler());
    }

    public TextHud(boolean enabled, int x, int y) {
        super(enabled, x, y);
        EventManager.INSTANCE.register(new TickHandler());
    }

    public TextHud(boolean enabled) {
        this(enabled, 0, 0);
    }

    protected abstract void getLines(List<String> lines, boolean example);

    protected void getLinesFrequent(List<String> lines, boolean example) {
    }

    @Override
    public void draw(UMatrixStack matrices, float x, float y, float scale, boolean example) {
        for (String line : lines) {
            drawLine(line, x, y, scale);
            y += 12 * scale;
        }
    }

    protected void drawLine(String line, float x, float y, float scale) {
        TextRenderer.drawScaledString(line, x, y, color.getRGB(), TextType.toType(textType), scale);
    }

    protected float getLineWidth(String line, float scale) {
        return TextRenderer.getStringWidth(line) * scale;
    }

    @Override
    protected void preRender(boolean example) {
        getLinesFrequent(lines, example);
    }

    // the superclass constructor measures the HUD before lines is assigned
    @Override
    protected float getWidth(float scale, boolean example) {
        float width = 0;
        if (lines != null) for (String line : lines) width = Math.max(width, getLineWidth(line, scale));
        return width;
    }

    @Override
    protected float getHeight(float scale, boolean example) {
        return lines == null || lines.isEmpty() ? 0 : (lines.size() * 12 - 4) * scale;
    }

    @Override
    public boolean shouldDrawBackground() {
        return super.shouldDrawBackground() && !lines.isEmpty();
    }

    private class TickHandler {
        @Subscribe
        @SuppressWarnings("UnusedMethod") // EventManager calls it through reflection
        private void onTick(TickEvent event) {
            if (event.stage != Stage.END || (!isEnabled() && !LegacyOneConfig.isEditing())) return;
            lines.clear();
            getLines(lines, LegacyOneConfig.isEditing());
        }
    }
}
