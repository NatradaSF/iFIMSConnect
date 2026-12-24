package sf.sfis.ifimsconnect.service;

import java.net.URI;
import java.net.http.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RedisEchoPublisherTest {
    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked") private final ValueOperations<String, String> values = mock(ValueOperations.class);
    private final HttpClient http = mock(HttpClient.class);
    private final WebSocket.Builder builder = mock(WebSocket.Builder.class, RETURNS_SELF);
    private final WebSocket socket = mock(WebSocket.class);
    private final FidsEchoProperties properties = new FidsEchoProperties();
    private RedisEchoPublisher publisher;
    private long seconds;

    @BeforeEach void setup() throws Exception {
        when(redis.opsForValue()).thenReturn(values);
        when(http.newWebSocketBuilder()).thenReturn(builder);
        when(builder.buildAsync(any(URI.class), any(WebSocket.Listener.class)))
                .thenReturn(CompletableFuture.completedFuture(socket));
        when(socket.sendText(anyString(), eq(true))).thenReturn(CompletableFuture.completedFuture(socket));
        properties.setAirports(List.of("BKK", "DMK", "CEI", "CNX", "HDY", "HKT"));
        properties.setDatasources(List.of("DEP", "ARR", "COUNTER", "GATE", "BELT"));
        properties.setIntervalMs(5000);
        properties.setControlResendMs(60000);
        properties.setWebsocketUrl("ws://localhost:8083/WebSocketServer");
        publisher = new RedisEchoPublisher(redis, new ObjectMapper(), properties, http) {
            @Override long nanoTime() { return java.util.concurrent.TimeUnit.SECONDS.toNanos(seconds); }
        };
    }
    @AfterEach void close() { publisher.stop(); }

    @Test void backsOffPerAirportAndResetsAfterRecovery() throws Exception {
        var bkk = URI.create(properties.getWebsocketUrl() + "/echobkk");
        var failure = CompletableFuture.<WebSocket>failedFuture(new java.net.ConnectException());
        when(builder.buildAsync(eq(bkk), any(WebSocket.Listener.class)))
                .thenReturn(failure).thenReturn(failure).thenReturn(failure).thenReturn(failure)
                .thenReturn(CompletableFuture.completedFuture(socket)).thenReturn(failure)
                .thenReturn(CompletableFuture.completedFuture(socket));
        when(values.get("BKK/DEP")).thenReturn("[]");
        publisher.publishAirport("BKK");
        publisher.publishAirport("DMK");
        verify(builder).buildAsync(eq(URI.create(properties.getWebsocketUrl() + "/echodmk")), any());
        int attempts = 1;
        for (int delay : List.of(10, 20, 40, 60)) {
            seconds += delay - 1;
            publisher.publishAirport("BKK");
            verify(builder, times(attempts)).buildAsync(eq(bkk), any());
            seconds++;
            publisher.publishAirport("BKK");
            verify(builder, times(++attempts)).buildAsync(eq(bkk), any());
        }
        verify(socket).sendText(anyString(), eq(true));
        when(socket.isInputClosed()).thenReturn(true, false);
        publisher.publishAirport("BKK");
        seconds += 10;
        publisher.publishAirport("BKK");
        verify(socket, times(2)).sendText(anyString(), eq(true));
        verify(builder, atLeastOnce()).connectTimeout(java.time.Duration.ofSeconds(5));
    }

    @Test void sendsEmptyArraysButSkipsMissingOrInvalidSnapshotsWithoutCallingDatabase() throws Exception {
        when(values.get("BKK/DEP")).thenReturn("[]");
        when(values.get("BKK/ARR")).thenReturn("{\"error\":\"bad\"}");
        publisher.publishAirport("BKK");
        var body = ArgumentCaptor.forClass(CharSequence.class);
        verify(socket).sendText(body.capture(), eq(true));
        assertThat(new ObjectMapper().readTree(body.getValue().toString()).path("DATA").isArray()).isTrue();
        assertThat(body.getValue().toString()).contains("DEP");
    }
    @Test void sendsControlsOnChangeAndNewSessionAndResendsAfterReconnect() throws Exception {
        when(values.get("BKK/DEP")).thenReturn("[]");
        when(values.get("BKK/DEVICES/CONFIG")).thenReturn("{\"devices\":[{\"dvname\":\"A\"}]}");
        when(values.get("BKK/DEVICES/SESSION"))
                .thenReturn("[{\"dvname\":\"A\",\"sessionId\":\"old\"}]");
        publisher.publishAirport("BKK");
        verify(socket, times(3)).sendText(anyString(), eq(true));
        clearInvocations(socket);
        publisher.publishAirport("BKK");
        verify(socket).sendText(anyString(), eq(true)); // Data repeats, unchanged controls do not.
        when(values.get("BKK/DEVICES/SESSION"))
                .thenReturn("[{\"dvname\":\"A\",\"sessionId\":\"new\"}]");
        clearInvocations(socket);
        publisher.publishAirport("BKK");
        verify(socket, times(3)).sendText(anyString(), eq(true));
        when(socket.isInputClosed()).thenReturn(true, false);
        clearInvocations(socket);
        publisher.publishAirport("BKK");
        verify(socket, times(3)).sendText(anyString(), eq(true));
    }
    @Test void publicationDoesNotUseRedisScriptsOrWriteLeaseKeys() throws Exception {
        when(values.get("DMK/DEP")).thenReturn("[]");
        publisher.publishAirport("DMK");
        verify(redis, atLeastOnce()).opsForValue();
        verifyNoMoreInteractions(redis);
        verify(values, never()).set(anyString(), anyString());
    }
    @Test void missingKeyIsLoggedOnlyOnTransitionAndRecoveryDoesNotStopPolling() throws Exception {
        var logger = (ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(RedisEchoPublisher.class);
        var appender = new ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent>();
        appender.start();
        logger.addAppender(appender);
        try {
            when(values.get("CNX/BELT")).thenReturn(null, null, "[]", "[]", null, null);
            for (int i = 0; i < 6; i++) publisher.publishAirport("CNX");
            var messages = appender.list.stream().map(ch.qos.logback.classic.spi.ILoggingEvent::getFormattedMessage).toList();
            assertThat(messages.stream().filter(m -> m.startsWith("Missing Redis key CNX/BELT;"))).hasSize(2);
            assertThat(messages.stream().filter(m -> m.startsWith("Redis key CNX/BELT is now available;"))).hasSize(1);
            assertThat(messages.stream().filter(m -> m.startsWith("Missing Redis key CNX/DEVICES/CONFIG;"))).hasSize(1);
            verify(values, times(6)).get("CNX/BELT");
            verify(socket, times(2)).sendText(anyString(), eq(true));
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

}
