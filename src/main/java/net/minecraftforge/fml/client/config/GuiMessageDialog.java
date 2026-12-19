package net.minecraftforge.fml.client.config;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

public class GuiMessageDialog extends DisconnectedScreen {
    protected String buttonText;

    public GuiMessageDialog(Screen nextScreen, String title, Component message, String buttonText) {
        super(nextScreen, title, message);
        this.buttonText = buttonText;
    }

    @Override
    public void init() {
        super.init();
        ((Button) buttons.get(0)).message = I18n.get(buttonText);
    }
}
