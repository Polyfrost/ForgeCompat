package cc.polyfrost.oneconfig.config.elements;

import cc.polyfrost.oneconfig.config.Config;
import cc.polyfrost.oneconfig.config.data.Mod;
import cc.polyfrost.oneconfig.config.data.ModType;

public class SubConfig extends Config {
    public SubConfig(String name, String configFile, String icon, boolean enabled, boolean canToggle) {
        super(new Mod(name, ModType.UTIL_QOL, icon), configFile, enabled, canToggle);
    }

    public SubConfig(String name, String configFile) {
        this(name, configFile, null, true, true);
    }
}
