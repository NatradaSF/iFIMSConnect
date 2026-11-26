package sf.sfis.ifimsconnect.utility;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;

/** One request context per call; JSON and XML share a trace without leaking thread state. */
public final class XmidsLog {
    private static final Logger LOG = LoggerFactory.getLogger("XMIDS_JSON");
    private static final Logger ERRORS = LoggerFactory.getLogger(XmidsLog.class);
    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .defaultPropertyInclusion(JsonInclude.Value.construct(
                    JsonInclude.Include.NON_NULL, JsonInclude.Include.NON_NULL))
            .build();
    private final String trace = UUID.randomUUID().toString();
    private final String operation;
    private final String airport;

    private XmidsLog(String operation, String hopo) {
        if (!"belt".equals(operation) && !"gate".equals(operation) && !"counter".equals(operation))
            throw new IllegalArgumentException("Unsupported XMIDS operation");
        this.operation = operation;
        this.airport = hopo != null && hopo.trim().matches("[a-zA-Z]{3}")
                ? hopo.trim().toUpperCase(Locale.ROOT) : "unknown";
    }

    public static XmidsLog received(String operation, String hopo, Object request) {
        XmidsLog context = new XmidsLog(operation, hopo);
        context.write("receive", "xmids_received", "success", null, request, null);
        return context;
    }

    public void rejected(Object request, RuntimeException error) {
        write("receive", error instanceof IllegalArgumentException ? "xmids_rejected" : "xmids_transform_failed",
                "failure", null, request, error);
    }

    public void sent(String queue, String xml, RuntimeException error) {
        write("send", "aos_send", error == null ? "success" : "failure", queue, xml, error);
    }

    private void write(String direction, String action, String outcome, String queue, Object payload, Throwable error) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("@timestamp", Instant.now().toString());
        event.put("service.name", "iFIMSConnect");
        event.put("event.action", action);
        event.put("event.outcome", outcome);
        event.put("trace.id", trace);
        event.put("airport", airport);
        event.put("operation", operation);
        if (queue != null) event.put("queue", queue);
        event.put("payload", payload);
        if (error != null) {
            event.put("error.type", error.getClass().getName());
            event.put("error.message", error.getMessage());
        }
        String previous = MDC.get("xmidsLogKey");
        try {
            MDC.put("xmidsLogKey", direction + "/" + airport + "/" + operation);
            LOG.info(MAPPER.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            ERRORS.warn("Could not serialize XMIDS log", e);
        } finally {
            if (previous == null) MDC.remove("xmidsLogKey");
            else MDC.put("xmidsLogKey", previous);
        }
    }
}
