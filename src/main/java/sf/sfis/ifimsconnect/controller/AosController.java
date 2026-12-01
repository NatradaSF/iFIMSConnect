package sf.sfis.ifimsconnect.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sf.sfis.ifimsconnect.service.SubscribeRequestService;

@RestController
@RequestMapping(value = "/api/aos", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Slf4j
public class AosController {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss")
            .withResolverStyle(ResolverStyle.STRICT);
    private final SubscribeRequestService service;

    public record ManualRequest(String hopo, String startTime, String endTime, String dataType) {
        public ManualRequest {
            if (hopo != null) hopo = hopo.trim().toUpperCase(java.util.Locale.ROOT);
        }
    }
    public record ManualResponse(boolean success, String operation, String message) { }

    @PostMapping(value = "/subscribe", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ManualResponse> subscribe(@RequestBody ManualRequest request) {
        validate(request);
        try {
            service.subscribe(request.hopo(), request.startTime(), request.endTime(), request.dataType());
            return sent("SUBSCRIBE");
        } catch (RuntimeException e) {
            return failed("SUBSCRIBE", e);
        }
    }

    @PostMapping(value = {"/dataset"}, consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ManualResponse> request(@RequestBody ManualRequest request) {
        validate(request);
        try {
            service.requestDataset(request.hopo(), request.startTime(), request.endTime(), request.dataType());
            return sent("DATASET");
        } catch (RuntimeException e) {
            return failed("DATASET", e);
        }
    }

    private static void validate(ManualRequest request) {
        if (request == null || request.startTime() == null || request.endTime() == null
                || request.dataType() == null || request.dataType().isBlank()) {
            throw new IllegalArgumentException("startTime, endTime and dataType are required");
        }
        if (request.hopo() == null || !request.hopo().matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("hopo is required and must be a 3-letter airport code");
        }
        LocalDateTime from, to;
        try {
            from = LocalDateTime.parse(request.startTime(), TIME);
            to = LocalDateTime.parse(request.endTime(), TIME);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Dates must be valid yyyy-MM-dd'T'HH:mm:ss values");
        }
        if (from.isAfter(to)) throw new IllegalArgumentException("startTime must not be after endTime");
        /* if (!java.util.Set.of("pl_turn", "pl_desk").contains(request.dataType())) {
            throw new IllegalArgumentException("dataType must be pl_turn or pl_desk");
        } */
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ManualResponse> badRequest(IllegalArgumentException error) {
        return ResponseEntity.badRequest().body(new ManualResponse(false, "", error.getMessage()));
    }

    private ResponseEntity<ManualResponse> sent(String operation) {
        return ResponseEntity.ok(new ManualResponse(true, operation,
                "Message sent to Artemis; AOS processing is not yet confirmed"));
    }

    private ResponseEntity<ManualResponse> failed(String operation, RuntimeException error) {
        log.error("Manual AOS {} failed", operation, error);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ManualResponse(false, operation, "Could not send message to Artemis; check application logs"));
    }
}
