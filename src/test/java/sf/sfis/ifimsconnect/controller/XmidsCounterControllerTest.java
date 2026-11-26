package sf.sfis.ifimsconnect.controller;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.io.StringReader;
import java.util.List;
import javax.xml.xpath.XPathFactory;
import org.xml.sax.InputSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import sf.sfis.ifimsconnect.MQArtemisProducer;
import sf.sfis.ifimsconnect.service.XmidsBeltService;
import sf.sfis.ifimsconnect.service.XmidsGateService;
import sf.sfis.ifimsconnect.service.XmidsCounterService;

class XmidsCounterControllerTest {
    private MQArtemisProducer producer;
    private MockMvc mvc;
    private ObjectNode request() {
        return new ObjectMapper().createObjectNode().put("URNO", "123").put("ADID", "D")
                .put("STDT", "20261125090000").put("CSGN", "THA123").put("HOPO", "DMK")
                .put("FLNU", "456").put("CKIC", "01A").put("CKEA", "20261125100000");
    }
    @BeforeEach void setup() {
        producer = mock(MQArtemisProducer.class);
        mvc = MockMvcBuilders.standaloneSetup(new XmidsController(new XmidsBeltService(producer),
                new XmidsGateService(producer), new XmidsCounterService(producer))).build();
    }
    private String xpath(String xml, String path) throws Exception {
        return XPathFactory.newInstance().newXPath().evaluate(path, new InputSource(new StringReader(xml)));
    }
    @Test void mapsCounterWithFlightIdentityAndDynamicQueue() throws Exception {
        mvc.perform(post("/api/xmids/counter").contentType("application/json").content(request().toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        var xml = ArgumentCaptor.forClass(String.class);
        verify(producer).sendMessage(eq("AOS_XMIDS_IN_DMK"), eq("DMK"), xml.capture());
        String path = "//pl_turn/pt_pd_departure/pl_departure";
        assertThat(xpath(xml.getValue(), "string(" + path + "/pl_desk_list/pl_desk/pdk_endactual)"))
                .isEqualTo("2026-11-25T10:00:00Z");
        assertThat(xpath(xml.getValue(), "string(//pl_desk/pdk_idseq)")).isEqualTo("456");
        assertThat(xpath(xml.getValue(), "string(//pdk_rcnt_counter)")).isEqualTo("01A");
        assertThat(xpath(xml.getValue(), "count(//pl_desk)")).isEqualTo("1");
        assertThat(xpath(xml.getValue(), "string(//pd_idseq)")).isEqualTo("123");
        assertThat(xpath(xml.getValue(), "count(//pd_idseq)")).isEqualTo("1");
        assertThat(xpath(xml.getValue(), "string(//pd_callsign)")).isEqualTo("THA123");
        assertThat(xpath(xml.getValue(), "string(//pd_sobt)")).isEqualTo("2026-11-25T09:00:00Z");
        assertThat(xpath(xml.getValue(), "string(//*[local-name()='originator'])")).isEqualTo("XMIDS");
        assertThat(xpath(xml.getValue(), "count(//pl_departuregate | //pl_baggagebelt | //pd_secondcall | //pd_asbt)")).isEqualTo("0");
    }
    @Test void rejectsMissingFieldsAndInvalidDateWithoutSending() throws Exception {
        for (String field : List.of("URNO", "ADID", "STDT", "CSGN", "HOPO", "CKIC", "FLNU", "CKEA")) {
            var body = request(); body.remove(field);
            mvc.perform(post("/api/xmids/counter").contentType("application/json").content(body.toString()))
                    .andExpect(status().isBadRequest());
        }
        for (ObjectNode body : new ObjectNode[]{request().put("ADID", "A"), request().put("FLNU", "0"), request().put("FLNU", "abc"), request().put("CKEA", ""),
                request().put("CKEA", "20260230000000"), request().put("CKIC", " ")}) {
            mvc.perform(post("/api/xmids/counter").contentType("application/json").content(body.toString()))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(producer);
    }
    @Test void mapsDispOnlyAndTogetherWithoutInventingCloseTime() throws Exception {
        for (boolean includeTime : new boolean[]{false, true}) {
            var body = request().put("DISP", "Y");
            if (!includeTime) body.remove("CKEA");
            mvc.perform(post("/api/xmids/counter").contentType("application/json").content(body.toString()))
                    .andExpect(status().isOk());
            var xml = ArgumentCaptor.forClass(String.class);
            verify(producer).sendMessage(eq("AOS_XMIDS_IN_DMK"), eq("DMK"), xml.capture());
            assertThat(xpath(xml.getValue(), "string(//pl_desk/pdk_checkinclassid)")).isEqualTo("Y");
            assertThat(xpath(xml.getValue(), "string(//pdk_idseq)")).isEqualTo("456");
            assertThat(xpath(xml.getValue(), "string(//pd_idseq)")).isEqualTo("123");
            assertThat(xpath(xml.getValue(), "count(//pl_desk)")).isEqualTo("1");
            assertThat(xpath(xml.getValue(), "count(//pdk_endactual)")).isEqualTo(includeTime ? "1" : "0");
            clearInvocations(producer);
        }
    }
    @Test void rejectsBlankDispWithoutSending() throws Exception {
        mvc.perform(post("/api/xmids/counter").contentType("application/json")
                .content(request().put("DISP", " ").toString())).andExpect(status().isBadRequest());
        verifyNoInteractions(producer);
    }
    @Test void reportsFailedSendToXmids() throws Exception {
        doThrow(new IllegalStateException("MQ down")).when(producer).sendMessage(anyString(), anyString(), anyString());
        mvc.perform(post("/api/xmids/counter").contentType("application/json").content(request().toString()))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.success").value(false));
    }
}
