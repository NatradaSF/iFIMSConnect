package sf.sfis.ifimsconnect.service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import sf.sfis.ifimsconnect.dto.SawasdeeRedisFlightDto;
import sf.sfis.ifimsconnect.utility.SawasdeeRedisMapper;

/** Reads the temporary HTTP endpoint exposing Redis datasets; does not query Oracle. */
@Component
public class SawasdeeRedisClient {
    private static final ObjectMapper JSON = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private final WebClient webClient;
    @Value("${sawasdee.api-url:http://192.168.10.9:8081/iFIMSConnect/getDataByDSName}")
    private String apiUrl = "http://192.168.10.9:8081/iFIMSConnect/getDataByDSName";
    @Value("${sawasdee.timeout-seconds:60}")
    private long timeoutSeconds = 60;

    public SawasdeeRedisClient(WebClient webClient) { this.webClient = webClient; }

    public List<SawasdeeRedisFlightDto> fetch(String ds, String hopo) throws JsonProcessingException {
        if (!List.of("ARR", "DEP").contains(ds)) throw new IllegalArgumentException("Invalid DS: " + ds);
        String body = webClient.get().uri(org.springframework.web.util.UriComponentsBuilder.fromUriString(apiUrl)
                .queryParam("DS", ds).queryParam("HOPO", hopo).build().toUri())
                .retrieve().bodyToMono(String.class).block(Duration.ofSeconds(timeoutSeconds));
        if (body == null || body.isBlank()) throw new IllegalStateException("Empty Redis response for " + ds + "/" + hopo);
        JsonNode rows = JSON.readTree(body);
        if (rows == null || !rows.isArray()) throw new IllegalArgumentException("Redis response must be an array: " + ds + "/" + hopo);
        List<SawasdeeRedisFlightDto> result = new ArrayList<>();
        for (JsonNode row : rows) result.add(SawasdeeRedisMapper.map(row, ds, hopo));
        return result;
    }
}
