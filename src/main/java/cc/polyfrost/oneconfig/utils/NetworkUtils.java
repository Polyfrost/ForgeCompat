package cc.polyfrost.oneconfig.utils;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class NetworkUtils {
    private NetworkUtils() {
    }

    @SuppressWarnings("deprecation") // URI rejects URLs that mods pass here, such as ones with spaces
    public static String getString(String url) {
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestProperty("User-Agent", "OneConfig/1.0.0");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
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

    @SuppressWarnings("deprecation") // the game may run Gson 2.2.4, which lacks the static JsonParser methods
    public static JsonElement getJsonElement(String url) {
        String body = getString(url);
        try {
            return body == null ? null : new JsonParser().parse(body);
        } catch (Exception e) {
            return null;
        }
    }
}
