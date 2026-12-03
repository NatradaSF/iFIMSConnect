package sf.sfis.ifimsconnect.service;

import java.net.URI;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Values are supplied by application.properties; no operational defaults live here. */
@ConfigurationProperties(prefix = "fids.echo")
public class FidsEchoProperties {
    private List<String> airports;
    private List<String> datasources;
    private String websocketUrl;
    private long intervalMs;
    private long controlResendMs;

    public List<String> getAirports() { return airports; }
    public void setAirports(List<String> value) { airports = value; }
    public List<String> getDatasources() { return datasources; }
    public void setDatasources(List<String> value) { datasources = value; }
    public String getWebsocketUrl() { return websocketUrl; }
    public void setWebsocketUrl(String value) { websocketUrl = value; }
    public long getIntervalMs() { return intervalMs; }
    public void setIntervalMs(long value) { intervalMs = value; }
    public long getControlResendMs() { return controlResendMs; }
    public void setControlResendMs(long value) { controlResendMs = value; }

    void validate() {
        requireCodes(airports, "airports", "[A-Z]{3}");
        requireCodes(datasources, "datasources", "[A-Z][A-Z0-9_]*");
        if (intervalMs <= 0) throw new IllegalArgumentException("Configure positive fids.echo.interval-ms");
        if (controlResendMs <= 0) throw new IllegalArgumentException("Configure positive fids.echo.control-resend-ms");
        if (websocketUrl == null || websocketUrl.isBlank())
            throw new IllegalArgumentException("Configure fids.echo.websocket-url");
        URI uri = URI.create(websocketUrl);
        if (uri.getHost() == null || !("ws".equals(uri.getScheme()) || "wss".equals(uri.getScheme())))
            throw new IllegalArgumentException("Invalid fids.echo.websocket-url");
    }

    private static void requireCodes(List<String> values, String name, String pattern) {
        if (values == null || values.isEmpty() || values.stream().anyMatch(v -> v == null || !v.matches(pattern)))
            throw new IllegalArgumentException("Configure valid fids.echo." + name);
    }
}
