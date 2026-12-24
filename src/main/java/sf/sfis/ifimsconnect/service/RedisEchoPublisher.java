package sf.sfis.ifimsconnect.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@EnableConfigurationProperties(FidsEchoProperties.class)
@ConditionalOnProperty(name = "fids.echo.enabled", havingValue = "true")
public class RedisEchoPublisher {
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Logger log = LoggerFactory.getLogger(RedisEchoPublisher.class);
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final FidsEchoProperties properties;
    private final HttpClient http;
    private final ExecutorService workers;
    private final Set<String> running = ConcurrentHashMap.newKeySet();
    private final Set<String> missingKeys = ConcurrentHashMap.newKeySet();
    private final Map<String, Channel> channels = new ConcurrentHashMap<>();
    private volatile boolean stopped;

    @org.springframework.beans.factory.annotation.Autowired
    public RedisEchoPublisher(StringRedisTemplate redis, ObjectMapper mapper, FidsEchoProperties properties) {
        this(redis, mapper, properties, HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
    }

    RedisEchoPublisher(StringRedisTemplate redis, ObjectMapper mapper, FidsEchoProperties properties, HttpClient http) {
        this.http = http;
        this.redis = redis;
        this.mapper = mapper;
        this.properties = properties;
        properties.validate();
        workers = Executors.newFixedThreadPool(Math.max(1, properties.getAirports().size()), task -> {
            Thread t = new Thread(task, "fids-redis-publisher"); t.setDaemon(true); return t;
        });
    }

    @Scheduled(fixedDelayString = "${fids.echo.interval-ms}")
    public void tick() {
        if (stopped) return;
        for (String configured : properties.getAirports()) {
            String hopo = configured.trim().toUpperCase(Locale.ROOT);
            if (!hopo.matches("[A-Z]{3}") || !running.add(hopo)) continue;
            workers.submit(() -> {
                try { publishAirport(hopo); }
                catch (Exception e) { log.error("FIDS Redis publication failed for {}", hopo, e); }
                finally { running.remove(hopo); }
            });
        }
    }

    long nanoTime() { return System.nanoTime(); }

    void publishAirport(String hopo) throws Exception {
        if (stopped) return;
        Channel channel = channels.computeIfAbsent(hopo, key -> new Channel());
        if (channel.retrySeconds > 0 && nanoTime() - channel.retryAt < 0) return;
        // Read latest snapshots only; no HTTP call back into this application or DB fallback.
        Map<String, String> data = new LinkedHashMap<>();
        for (String ds : properties.getDatasources()) {
            try {
                String key = hopo + "/" + ds;
                String raw = redis.opsForValue().get(key);
                if (raw == null) {
                    reportMissing(key);
                    continue;
                }
                JsonNode rows = mapper.readTree(raw);
                if (rows == null || !rows.isArray()) throw new IllegalArgumentException("Expected JSON array");
                data.put(ds, mapper.createObjectNode().put("TYPE", ds).set("DATA", rows).toString());
                reportAvailable(key);
            } catch (Exception e) { log.warn("Cannot read Redis snapshot {}/{}", hopo, ds, e); }
        }
        List<DeviceCommandPlanner.Command> commands = new ArrayList<>();
        String settingsKey = hopo + "/DEVICES/CONFIG";
        String rawSettings = redis.opsForValue().get(settingsKey);
        if (rawSettings != null) {
            try {
                List<JsonNode> sessions = new ArrayList<>();
                String raw = redis.opsForValue().get(hopo + "/DEVICES/SESSION");
                if (raw != null) {
                    JsonNode list = mapper.readTree(raw);
                    if (list == null || !list.isArray()) throw new IllegalArgumentException("Expected session array");
                    list.forEach(sessions::add);
                }
                commands = DeviceCommandPlanner.plan(mapper.readTree(rawSettings), sessions, mapper);
                reportAvailable(settingsKey);
            } catch (Exception e) { log.error("Cannot plan device commands for {}; data publication continues", hopo, e); }
        } else reportMissing(settingsKey);

        try {
            channel.connect(properties.getWebsocketUrl().replaceAll("/+$", "") + "/echo" + hopo.toLowerCase(Locale.ROOT));
            for (String json : data.values()) channel.send(json);
            Set<String> active = new HashSet<>();
            long now = System.currentTimeMillis();
            for (var command : commands) {
                String key = command.sessionId() + ":" + command.type();
                active.add(key);
                Sent previous = channel.sent.get(key);
                if (previous == null || !previous.json().equals(command.json())
                        || now - previous.time() >= properties.getControlResendMs()) {
                    channel.send(command.json());
                    channel.sent.put(key, new Sent(command.json(), now));
                }
            }
            channel.sent.keySet().retainAll(active);
            if (channel.retrySeconds > 0) {
                channel.retrySeconds = 0;
                log.info("WebSocket route {} recovered", hopo);
            }
        } catch (Exception e) {
            channel.close();
            if (stopped) return;
            boolean first = channel.retrySeconds == 0;
            channel.retrySeconds = first ? 10 : Math.min(60, channel.retrySeconds * 2);
            channel.retryAt = nanoTime() + TimeUnit.SECONDS.toNanos(channel.retrySeconds);
            Throwable cause = e instanceof ExecutionException && e.getCause() != null ? e.getCause() : e;
            log.warn("WebSocket route {} failed ({}), retry in {}s", hopo, cause.toString(), channel.retrySeconds);
            if (first) log.debug("WebSocket route {} failure details", hopo, e);
        }
    }

    private void reportMissing(String key) {
        if (missingKeys.add(key))
            log.warn("Missing Redis key {}; skipping until data is available (repeated warnings suppressed)", key);
    }

    private void reportAvailable(String key) {
        if (missingKeys.remove(key)) log.info("Redis key {} is now available; resuming publication", key);
    }

    private record Sent(String json, long time) {}
    private final class Channel {
        private int retrySeconds;
        private long retryAt;
        private WebSocket socket;
        private volatile boolean closed = true;
        private final Map<String, Sent> sent = new ConcurrentHashMap<>();

        void connect(String url) throws Exception {
            if (socket != null && !closed && !socket.isOutputClosed() && !socket.isInputClosed()) return;
            close();
            WebSocket connected = http.newWebSocketBuilder().connectTimeout(CONNECT_TIMEOUT)
                    .buildAsync(URI.create(url), new WebSocket.Listener() {
                        @Override public void onOpen(WebSocket ws) { ws.request(1); }
                        @Override public CompletionStage<?> onText(WebSocket ws, CharSequence text, boolean last) {
                            ws.request(1); return null;
                        }
                        @Override public CompletionStage<?> onClose(WebSocket ws, int status, String reason) {
                            closed = true; return null;
                        }
                        @Override public void onError(WebSocket ws, Throwable e) { closed = true; }
                    }).get(CONNECT_TIMEOUT.plusSeconds(1).toMillis(), TimeUnit.MILLISECONDS);
            socket = connected;
            closed = socket.isInputClosed() || socket.isOutputClosed();
            sent.clear(); // Reconnect always resends the current control state.
        }

        void send(String json) throws Exception {
            if (stopped || closed) throw new IllegalStateException("WebSocket closed");
            socket.sendText(json, true).get(2, TimeUnit.SECONDS);
        }

        void close() {
            closed = true;
            if (socket != null) socket.abort();
            sent.clear();
        }
    }

    @PreDestroy
    public void stop() {
        stopped = true;
        workers.shutdownNow();
        channels.values().forEach(Channel::close);
    }
}
