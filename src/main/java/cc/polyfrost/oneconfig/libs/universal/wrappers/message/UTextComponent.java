package cc.polyfrost.oneconfig.libs.universal.wrappers.message;

import cc.polyfrost.oneconfig.libs.universal.ChatColor;
import cc.polyfrost.oneconfig.libs.universal.UChat;
import net.minecraft.text.LiteralText;

public class UTextComponent extends LiteralText {
    @SuppressWarnings("VariableNameSameAsType") // mirrors the Kotlin companion that OneConfig v0 mods call
    public static final Companion Companion = new Companion();

    public UTextComponent(String text) {
        super(UChat.addColor(text));
    }

    public static final class Companion {
        private Companion() {
        }

        public String stripFormatting(String text) {
            return ChatColor.Companion.stripControlCodes(text);
        }
    }
}
