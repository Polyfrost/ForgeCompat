package cc.polyfrost.oneconfig.config.core;

import cc.polyfrost.oneconfig.libs.universal.UKeyboard;
import net.minecraft.client.Options;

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
        for (int key : keyBinds) if (!UKeyboard.isKeyDown(key)) return false;
        return true;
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
