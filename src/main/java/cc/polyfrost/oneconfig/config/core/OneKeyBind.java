package cc.polyfrost.oneconfig.config.core;

import cc.polyfrost.oneconfig.libs.universal.UKeyboard;
import net.minecraft.client.Options;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;

public class OneKeyBind {
    protected final ArrayList<Integer> keyBinds = new ArrayList<>();
    private transient Runnable runnable;

    public OneKeyBind(int... keys) {
        for (int key : keys) keyBinds.add(key);
    }

    public OneKeyBind() {
    }

    public boolean isActive() {
        if (keyBinds.isEmpty()) return false;
        for (int key : keyBinds) if (!UKeyboard.isKeyDown(key) && !isOtherSideDown(key)) return false;
        return true;
    }

    // OneConfig doesn't record which side a modifier was on when it's combined with other keys
    private boolean isOtherSideDown(int key) {
        if (keyBinds.size() == 1) return false;
        if (key == Keyboard.KEY_LSHIFT || key == Keyboard.KEY_RSHIFT) return UKeyboard.isShiftKeyDown();
        if (key == Keyboard.KEY_LMENU || key == Keyboard.KEY_RMENU) return UKeyboard.isAltKeyDown();
        if (key == Keyboard.KEY_LCONTROL) return Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
        if (key == Keyboard.KEY_RCONTROL) return Keyboard.isKeyDown(Keyboard.KEY_LCONTROL);
        if (key == Keyboard.KEY_LMETA) return Keyboard.isKeyDown(Keyboard.KEY_RMETA);
        return key == Keyboard.KEY_RMETA && Keyboard.isKeyDown(Keyboard.KEY_LMETA);
    }

    public void run() {
        if (runnable != null) runnable.run();
    }

    public void setRunnable(Runnable runnable) {
        this.runnable = runnable;
    }

    @SuppressWarnings("NonApiType") // OneConfig v0 API signature that mods link against
    public ArrayList<Integer> getKeyBinds() {
        return keyBinds;
    }

    public int getSize() {
        return keyBinds.size();
    }

    public void clearKeys() {
        keyBinds.clear();
    }

    public void addKey(int key) {
        keyBinds.add(key);
    }

    public String getDisplay() {
        StringBuilder out = new StringBuilder();
        for (int key : keyBinds) {
            if (out.length() > 0) out.append(" + ");
            out.append(Options.getKeyName(key));
        }
        return out.toString();
    }
}
