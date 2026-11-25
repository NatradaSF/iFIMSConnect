package sf.sfis.ifimsconnect.utility;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/** One JSON object per line; XML newlines are escaped by Jackson. */
public final class EsbRequestLog {
    private static final Logger LOG = LoggerFactory.getLogger("ESB_REQUEST_JSON");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private EsbRequestLog() { }

    public static void write(String action, String outcome, String airport, String queue,
            String payload, Throwable error) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("@timestamp", Instant.now().toString());
        event.put("service.name", "iFIMSConnect");
        event.put("event.action", action);
        event.put("event.outcome", outcome);
        event.put("trace.id", MDC.get("esbRequestTraceId"));
        event.put("airport", airport);
        if (queue != null) event.put("queue", queue);
        event.put("payload", payload);
        if (error != null) {
            event.put("error.type", error.getClass().getName());
            event.put("error.message", error.getMessage());
        }
        /*try {
            LOG.info(MAPPER.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            LOG.warn("Could not serialize ESB request log", e);
        }*/
    }
}
