package sf.sfis.ifimsconnect.service;

import static org.assertj.core.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import com.fasterxml.jackson.databind.ObjectMapper;
import sf.sfis.ifimsconnect.dto.SawasdeeArrivalDto;
import sf.sfis.ifimsconnect.dto.SawasdeeDepartureDto;
import sf.sfis.ifimsconnect.utility.SawasdeeRedisMapper;

class SawasdeeRedisClientTest {
    @Test
    void retainsExactFieldSetsFromActualArrivalAndDepartureResponses() throws Exception {
        var json = new ObjectMapper();
        for (String ds : java.util.List.of("ARR", "DEP")) {
            String body;
            try (var input = getClass().getResourceAsStream("/sawasdee/redis-" + ds.toLowerCase() + ".json")) {
                assertThat(input).isNotNull();
                body = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }
            var url = new AtomicReference<String>();
            var web = WebClient.builder().exchangeFunction(request -> {
                url.set(request.url().toString());
                return Mono.just(ClientResponse.create(HttpStatus.OK).header("Content-Type", "application/json").body(body).build());
            }).build();
            var rows = configuredClient(web).fetch(ds, "BKK");
            assertThat(url.get()).contains("192.168.10.9:8081/iFIMSConnect/getDataByDSName", "DS=" + ds, "HOPO=BKK");
            assertThat(rows).hasSize(1);
            assertThat(rows.get(0)).isInstanceOf(ds.equals("ARR") ? SawasdeeArrivalDto.class : SawasdeeDepartureDto.class);
            var source = json.readTree(body).get(0);
            var output = json.valueToTree(rows.get(0));
            assertThat(output).isEqualTo(source); // Actual fixture values are already strings, including spaces.
            assertThat(output.has("STDT")).isFalse();
            assertThat(output.has("ID")).isFalse();
            assertThat(output.has("APC3")).isFalse();
            assertThat(output.has(ds.equals("ARR") ? "STA" : "STD")).isTrue();
            assertThat(output.has(ds.equals("ARR") ? "SOBT" : "SIBT")).isFalse();
        }
    }

    @Test
    void preservesUnknownFieldsAndWhitespaceWhileConvertingAllValuesToStrings() throws Exception {
        var json = new ObjectMapper();
        var dto = SawasdeeRedisMapper.map(json.readTree("""
            {"URNO":123,"NEW_FIELD":"test","AIBT":null,"EXIT":" ","TERMINAL":"TERMINAL 1|อาคาร 1"}
            """), "ARR", "CNX");
        var out = json.valueToTree(dto);
        assertThat(out.size()).isEqualTo(5);
        assertThat(out.get("URNO").asText()).isEqualTo("123");
        assertThat(out.get("AIBT").asText()).isEmpty();
        assertThat(out.get("EXIT").asText()).isEqualTo(" ");
        assertThat(out.get("NEW_FIELD").asText()).isEqualTo("test");
        assertThat(out.get("TERMINAL").asText()).contains("อาคาร 1");
        out.fields().forEachRemaining(field -> assertThat(field.getValue().isTextual()).isTrue());
    }

    @Test
    void rejectsHttpErrorsAndMalformedPayloadsRatherThanTreatingThemAsEmptyData() {
        for (String body : new String[]{"", "null", "{}", "[null]", "[] []", "[{\"nested\":{}}]"}) {
            assertThatThrownBy(() -> client(body, HttpStatus.OK).fetch("ARR", "BKK")).isInstanceOf(Exception.class);
        }
        assertThatThrownBy(() -> client("[]", HttpStatus.INTERNAL_SERVER_ERROR).fetch("DEP", "HDY"))
                .isInstanceOf(Exception.class);
    }

    private SawasdeeRedisClient client(String body, HttpStatus status) {
        return configuredClient(WebClient.builder().exchangeFunction(request -> Mono.just(
                ClientResponse.create(status).header("Content-Type", MediaType.APPLICATION_JSON_VALUE).body(body).build())).build());
    }
    private SawasdeeRedisClient configuredClient(WebClient web) {
        var client = new SawasdeeRedisClient(web);
        org.springframework.test.util.ReflectionTestUtils.setField(client, "apiUrl",
                "http://192.168.10.9:8081/iFIMSConnect/getDataByDSName");
        org.springframework.test.util.ReflectionTestUtils.setField(client, "timeoutSeconds", 60L);
        return client;
    }

}