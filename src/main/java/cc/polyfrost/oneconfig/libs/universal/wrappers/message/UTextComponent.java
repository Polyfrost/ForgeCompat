package cc.polyfrost.oneconfig.libs.universal.wrappers.message;

import cc.polyfrost.oneconfig.libs.universal.ChatColor;
import net.minecraft.text.LiteralText;

import java.util.regex.Pattern;

public class UTextComponent extends LiteralText {
    @SuppressWarnings("VariableNameSameAsType") // mirrors the Kotlin companion that OneConfig v0 mods call
    public static final Companion Companion = new Companion();

    private static final Pattern COLOR_CODE = Pattern.compile("(?<!\\\\)&(?=[0-9a-fk-or])");

    public UTextComponent(String text) {
        super(COLOR_CODE.matcher(text).replaceAll("§"));
    }

    public static final class Companion {
        private Companion() {
        }

        public String stripFormatting(String text) {
            return ChatColor.Companion.stripControlCodes(text);
        }
    }
}
