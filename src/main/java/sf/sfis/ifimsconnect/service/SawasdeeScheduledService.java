package sf.sfis.ifimsconnect.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;
import sf.sfis.ifimsconnect.MQArtemisProducer;
import sf.sfis.ifimsconnect.dto.SawasdeeRedisFlightDto;

@Service
@Slf4j
@ConditionalOnProperty(name = "sawasdee.enabled", havingValue = "true")
public class SawasdeeScheduledService {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final List<String> AIRPORTS = List.of("BKK", "DMK", "CNX", "CEI", "HKT", "HDY");
    private final SawasdeeRedisClient client;
    private final MQArtemisProducer producer;
    @Value("${sawasdee.arr-queue:AQ_TO_FIDS_AOT_SAWASDEE_A}")
    private String arrivalQueue = "AQ_TO_FIDS_AOT_SAWASDEE_A";
    @Value("${sawasdee.dep-queue:AQ_TO_FIDS_AOT_SAWASDEE_D}")
    private String departureQueue = "AQ_TO_FIDS_AOT_SAWASDEE_D";

    public SawasdeeScheduledService(SawasdeeRedisClient client, MQArtemisProducer producer) {
        this.client = client;
        this.producer = producer;
    }

    @Scheduled(cron = "${sawasdee.cron:0 */5 * * * *}", zone = "UTC")
    public void publishFlights() throws JsonProcessingException {
        // Fetch all twelve endpoints before publishing; a failed fetch must not send partial airport data.
        List<SawasdeeRedisFlightDto> arrivals = fetchAll("ARR");
        List<SawasdeeRedisFlightDto> departures = fetchAll("DEP");
        String arrivalJson = JSON.writeValueAsString(arrivals);
        String departureJson = JSON.writeValueAsString(departures);
        producer.sendJsonMessage(arrivalQueue, arrivalJson);
        producer.sendJsonMessage(departureQueue, departureJson);
        log.info("SAWASDEE published Redis snapshots: airports={} arrivals={} departures={}",
                AIRPORTS.size(), arrivals.size(), departures.size());
    }

    private List<SawasdeeRedisFlightDto> fetchAll(String ds) throws JsonProcessingException {
        List<SawasdeeRedisFlightDto> flights = new ArrayList<>();
        for (String hopo : AIRPORTS) {
            var rows = client.fetch(ds, hopo);
            log.info("SAWASDEE fetched: DS={} HOPO={} flights={}", ds, hopo, rows.size());
            flights.addAll(rows);
        }
        return flights;
    }
}