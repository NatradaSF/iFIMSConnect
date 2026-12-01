package sf.sfis.ifimsconnect.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import sf.sfis.ifimsconnect.service.SubscribeRequestService;

class AosManualControllerTest {
    private SubscribeRequestService service;
    private MockMvc mvc;
    private static final String BODY = """
        {"hopo":"BKK","startTime":"2026-11-24T00:00:00","endTime":"2026-11-25T23:59:59","dataType":"pl_turn"}
        """;

    @BeforeEach void setup() {
        service = mock(SubscribeRequestService.class);
        mvc = MockMvcBuilders.standaloneSetup(new AosController(service)).build();
    }

    @Test void subscribeCallsExistingService() throws Exception {
        mvc.perform(post("/api/aos/subscribe").contentType("application/json").content(BODY))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        verify(service).subscribe("BKK", "2026-11-24T00:00:00", "2026-11-25T23:59:59", "pl_turn");
        verifyNoMoreInteractions(service);
    }

    @Test void datasetCallsDatasetService() throws Exception {
            mvc.perform(post("/api/aos/dataset").contentType("application/json").content(BODY))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.operation").value("DATASET"));
        verify(service).requestDataset("BKK", "2026-11-24T00:00:00", "2026-11-25T23:59:59", "pl_turn");
    }

    @Test void forwardsAirportForBothOperationsAndNormalizesCase() throws Exception {
        for (String airport : new String[]{"BKK", "DMK", "CNX", "CEI", "HKT", "HDY"}) {
            String body = BODY.replace("BKK", " " + airport.toLowerCase(java.util.Locale.ROOT) + " ");
            mvc.perform(post("/api/aos/subscribe").contentType("application/json").content(body))
                    .andExpect(status().isOk());
            mvc.perform(post("/api/aos/dataset").contentType("application/json").content(body))
                    .andExpect(status().isOk());
            verify(service).subscribe(airport, "2026-11-24T00:00:00", "2026-11-25T23:59:59", "pl_turn");
            verify(service).requestDataset(airport, "2026-11-24T00:00:00", "2026-11-25T23:59:59", "pl_turn");
        }
        verifyNoMoreInteractions(service);
    }

    @Test void missingOrInvalidAirportDoesNotSend() throws Exception {
        for (String body : new String[]{BODY.replace("\"hopo\":\"BKK\",", ""),
                BODY.replace("\"BKK\"", "null"), BODY.replace("BKK", ""),
                BODY.replace("BKK", "BKK/../CNX"), BODY.replace("BKK", "12A"), BODY.replace("BKK", "BK")}) {
            for (String operation : new String[]{"subscribe", "dataset"}) {
                mvc.perform(post("/api/aos/" + operation).contentType("application/json").content(body))
                        .andExpect(status().isBadRequest());
            }
        }
        verifyNoInteractions(service);
    }

    @Test void invalidInputsDoNotSendMessages() throws Exception {
        for (String body : new String[]{"{}", "not-json", BODY.replace("11-24", "02-30"),
                BODY.replace("2026-11-24T00:00:00", "2026-11-26T00:00:00"),
                BODY.replace("pl_turn", ""), BODY.replace("pl_turn", " "),
                BODY.replace("\"pl_turn\"", "null")}) {
            for (String operation : new String[]{"subscribe", "dataset"}) {
                mvc.perform(post("/api/aos/" + operation).contentType("application/json").content(body))
                        .andExpect(status().isBadRequest());
            }
        }
        verifyNoInteractions(service);
    }

    @Test void forwardsOtherDataTypesWithoutRestrictingToFlightOrDesk() throws Exception {
        for (String dataType : new String[]{"pl_desk", "if_adexpmessage", "another_data_type"}) {
            String body = BODY.replace("pl_turn", dataType);
            mvc.perform(post("/api/aos/subscribe").contentType("application/json").content(body))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
            mvc.perform(post("/api/aos/dataset").contentType("application/json").content(body))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
            verify(service).subscribe("BKK", "2026-11-24T00:00:00", "2026-11-25T23:59:59", dataType);
            verify(service).requestDataset("BKK", "2026-11-24T00:00:00", "2026-11-25T23:59:59", dataType);
        }
        verifyNoMoreInteractions(service);
    }

    @Test void failedSendDoesNotReturnSuccess() throws Exception {
        doThrow(new IllegalStateException("Broker unavailable")).when(service).subscribe(anyString(), anyString(), anyString(), anyString());
        mvc.perform(post("/api/aos/subscribe").contentType("application/json").content(BODY))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.success").value(false));
        mvc.perform(get("/api/aos/subscribe")).andExpect(status().isMethodNotAllowed());
    }
}
