package cc.polyfrost.oneconfig.utils;

import cc.polyfrost.oneconfig.libs.universal.UDesktop;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class NetworkUtils {
    private NetworkUtils() {
    }

    public static String getString(String url) {
        return getString(url, "OneConfig/1.0.0", 5000, false);
    }

    @SuppressWarnings("deprecation") // URI rejects URLs that mods pass here, such as ones with spaces
    public static String getString(String url, String userAgent, int timeout, boolean useCaches) {
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestProperty("User-Agent", userAgent);
            connection.setConnectTimeout(timeout);
            connection.setReadTimeout(timeout);
            connection.setUseCaches(useCaches);
            try (InputStreamReader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                StringBuilder out = new StringBuilder();
                char[] buffer = new char[4096];
                for (int n; (n = reader.read(buffer)) != -1;) out.append(buffer, 0, n);
                return out.toString();
            }
        } catch (Exception e) {
            return null;
        }
    }

    public static void browseLink(String uri) {
        UDesktop.browse(URI.create(uri));
    }

    public static JsonElement getJsonElement(String url) {
        return getJsonElement(url, "OneConfig/1.0.0", 5000, false);
    }

    @SuppressWarnings("deprecation") // the game may run Gson 2.2.4, which lacks the static JsonParser methods
    public static JsonElement getJsonElement(String url, String userAgent, int timeout, boolean useCaches) {
        String body = getString(url, userAgent, timeout, useCaches);
        try {
            return body == null ? null : new JsonParser().parse(body);
        } catch (Exception e) {
            return null;
        }
    }
}
