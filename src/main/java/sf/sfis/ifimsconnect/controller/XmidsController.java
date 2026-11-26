package sf.sfis.ifimsconnect.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sf.sfis.ifimsconnect.dto.XmidsBeltRequest;
import sf.sfis.ifimsconnect.dto.XmidsGateRequest;
import sf.sfis.ifimsconnect.dto.XmidsCounterRequest;
import sf.sfis.ifimsconnect.service.XmidsCounterService;
import sf.sfis.ifimsconnect.service.XmidsGateService;
import sf.sfis.ifimsconnect.service.XmidsBeltService;

@RestController
@RequestMapping(value = "/api/xmids", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Slf4j
public class XmidsController {
    private final XmidsBeltService service;
    private final XmidsGateService gateService;
    private final XmidsCounterService counterService;
    public record Result(boolean success, String message) { }

    @PostMapping(value = "/belt", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Result> updateBelt(@RequestBody XmidsBeltRequest request) {
        try {
            service.send(request);
            return ResponseEntity.ok(new Result(true, "Message sent to Artemis; AOS processing is not yet confirmed"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new Result(false, e.getMessage()));
        } catch (RuntimeException e) {
            log.error("XMIDS baggage belt send failed", e);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new Result(false, "Could not send XMIDS message; check application logs"));
        }
    }
    @PostMapping(value = "/gate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Result> updateGate(@RequestBody XmidsGateRequest request) {
        try {
            gateService.send(request);
            return ResponseEntity.ok(new Result(true, "Message sent to Artemis; AOS processing is not yet confirmed"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new Result(false, e.getMessage()));
        } catch (RuntimeException e) {
            log.error("XMIDS gate send failed", e);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new Result(false, "Could not send XMIDS message; check application logs"));
        }
    }
    @PostMapping(value = "/counter", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Result> updateCounter(@RequestBody XmidsCounterRequest request) {
        try {
            counterService.send(request);
            return ResponseEntity.ok(new Result(true, "Message sent to Artemis; AOS processing is not yet confirmed"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new Result(false, e.getMessage()));
        } catch (RuntimeException e) {
            log.error("XMIDS counter send failed", e);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new Result(false, "Could not send XMIDS message; check application logs"));
        }
    }
}
