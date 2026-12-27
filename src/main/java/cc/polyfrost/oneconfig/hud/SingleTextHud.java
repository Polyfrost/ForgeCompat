package cc.polyfrost.oneconfig.hud;

import cc.polyfrost.oneconfig.config.annotations.Color;
import cc.polyfrost.oneconfig.config.annotations.Dropdown;
import cc.polyfrost.oneconfig.config.annotations.Switch;
import cc.polyfrost.oneconfig.config.annotations.Text;
import cc.polyfrost.oneconfig.config.core.OneColor;
import cc.polyfrost.oneconfig.libs.universal.UMatrixStack;
import cc.polyfrost.oneconfig.renderer.TextRenderer;
import cc.polyfrost.oneconfig.renderer.TextRenderer.TextType;

import java.util.List;

public abstract class SingleTextHud extends TextHud {
    @Switch(name = "Brackets")
    protected boolean brackets;
    @Color(name = "Brackets Color")
    protected OneColor bracketsColor = new OneColor(0xFFFFFFFF);
    @Text(name = "Title")
    protected String title;
    @Dropdown(name = "Title Location", options = {"Left", "Right"})
    protected int titleLocation;

    public SingleTextHud(String title, boolean enabled, float x, float y, float scale, boolean background, boolean rounded, float cornerRadius, float paddingX, float paddingY, OneColor bgColor, boolean border, float borderSize, OneColor borderColor) {
        super(enabled, x, y, scale, background, rounded, cornerRadius, paddingX, paddingY, bgColor, border, borderSize, borderColor);
        this.title = title;
    }

    public SingleTextHud(String title, boolean enabled, int x, int y) {
        super(enabled, x, y);
        this.title = title;
    }

    public SingleTextHud(String title, boolean enabled) {
        this(title, enabled, 0, 0);
    }

    protected abstract String getText(boolean example);

    protected String getTextFrequent(boolean example) {
        return null;
    }

    @Override
    protected void getLines(List<String> lines, boolean example) {
        lines.add(getCompleteText(getText(example)));
    }

    @Override
    protected void getLinesFrequent(List<String> lines, boolean example) {
        String text = getTextFrequent(example);
        if (text == null) return;
        lines.clear();
        lines.add(getCompleteText(text));
    }

    @Override
    public void draw(UMatrixStack matrices, float x, float y, float scale, boolean example) {
        if (lines.isEmpty()) return;
        if (brackets) {
            TextRenderer.drawScaledString("[", x, y, bracketsColor.getRGB(), TextType.toType(textType), scale);
            x += getLineWidth("[", scale);
            TextRenderer.drawScaledString("]", x + getLineWidth(lines.getFirst(), scale), y, bracketsColor.getRGB(), TextType.toType(textType), scale);
        }
        drawLine(lines.getFirst(), x, y, scale);
    }

    protected final String getCompleteText(String text) {
        if (title.isBlank()) return text;
        return titleLocation == 0 ? title + ": " + text : text + " " + title;
    }

    @Override
    protected float getWidth(float scale, boolean example) {
        if (lines == null || lines.isEmpty()) return 0f;
        return getLineWidth(brackets ? "[" + lines.getFirst() + "]" : lines.getFirst(), scale);
    }
}
