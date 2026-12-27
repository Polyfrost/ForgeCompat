package cc.polyfrost.oneconfig.libs.universal;

import org.polyfrost.oneconfig.api.platform.v1.DesktopHelper;

import java.net.URI;

public final class UDesktop {
    private UDesktop() {
    }

    public static boolean browse(URI uri) {
        return DesktopHelper.browse(uri);
    }
}
