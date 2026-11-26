package sf.sfis.ifimsconnect.controller;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.io.StringReader;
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

class XmidsGateControllerTest {
    private MQArtemisProducer producer;
    private MockMvc mvc;
    private ObjectNode request() {
        return new ObjectMapper().createObjectNode().put("URNO", "123").put("ADID", "D")
                .put("STDT", "20261124090000").put("CSGN", "THA123").put("HOPO", "CNX");
    }
    @BeforeEach void setup() {
        producer = mock(MQArtemisProducer.class);
        mvc = MockMvcBuilders.standaloneSetup(new XmidsController(
                new XmidsBeltService(producer), new XmidsGateService(producer), new sf.sfis.ifimsconnect.service.XmidsCounterService(producer))).build();
    }
    private String send(ObjectNode body) throws Exception {
        mvc.perform(post("/api/xmids/gate").contentType("application/json").content(body.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        var xml = ArgumentCaptor.forClass(String.class);
        verify(producer).sendMessage(eq("AOS_XMIDS_IN_CNX"), eq("CNX"), xml.capture());
        clearInvocations(producer);
        return xml.getValue();
    }
    private String xpath(String xml, String path) throws Exception {
        return XPathFactory.newInstance().newXPath().evaluate(path, new InputSource(new StringReader(xml)));
    }
    @Test void mapsAllSixFieldsIndividuallyWithoutSendingOtherTimes() throws Exception {
        for (String field : new String[]{"GD1X", "GD2X", "GD1Y", "GD2Y", "FCAL", "ASBT"}) {
            var body = request().put(field, "20261124103000");
            if (field.startsWith("GD")) body.put("GTD" + field.charAt(2), "A" + field.charAt(2));
            String xml = send(body);
            String tag = field.endsWith("X") ? "pdg_begingateactual" : field.endsWith("Y") ? "pdg_endactual"
                    : field.equals("FCAL") ? "pd_secondcall" : "pd_asbt";
            assertThat(xpath(xml, "string(//" + tag + ")")).isEqualTo("2026-11-24T10:30:00Z");
            assertThat(xpath(xml, "count(//pdg_begingateactual | //pdg_endactual | //pd_secondcall | //pd_asbt)")).isEqualTo("1");
            assertThat(xpath(xml, "count(//pd_idseq)")).isEqualTo("1");
            assertThat(xpath(xml, "string(//pd_idseq)")).isEqualTo("123");
            assertThat(xpath(xml, "string(//pd_callsign)")).isEqualTo("THA123");
            assertThat(xpath(xml, "string(//pd_sobt)")).isEqualTo("2026-11-24T09:00:00Z");
            assertThat(xpath(xml, "string(//*[local-name()='originator'])")).isEqualTo("XMIDS");
            assertThat(xpath(xml, "count(//pl_arrival)")).isEqualTo("0");
            if (field.startsWith("GD")) assertThat(xpath(xml, "string(//pdg_rgt_gate)")).isEqualTo("A" + field.charAt(2));
            else assertThat(xpath(xml, "count(//pl_departuregate)")).isEqualTo("0");
        }
    }
    @Test void groupsChangedTimesByGate() throws Exception {
        String xml = send(request().put("GTD1", "A1").put("GTD2", "A2")
                .put("GD1X", "20261124100000").put("GD1Y", "20261124110000").put("GD2Y", "20261124120000"));
        assertThat(xpath(xml, "count(//pl_departuregate)")).isEqualTo("2");
        assertThat(xpath(xml, "count(//pl_departuregate[pdg_rgt_gate='A2']/pdg_begingateactual)")).isEqualTo("0");
        assertThat(xpath(xml, "string(//pl_departuregate[pdg_rgt_gate='A1']/pdg_endactual)")).isEqualTo("2026-11-24T11:00:00Z");
    }
    @Test void rejectsInvalidRequestsAndReportsBrokerFailure() throws Exception {
        for (ObjectNode body : new ObjectNode[]{request(), request().put("GD1X", "20261124100000"),
                request().put("ADID", "A").put("ASBT", "20261124100000"), request().put("ASBT", ""),
                request().put("ASBT", "20260230000000")}) {
            mvc.perform(post("/api/xmids/gate").contentType("application/json").content(body.toString()))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(producer);
        doThrow(new IllegalStateException("MQ down")).when(producer).sendMessage(anyString(), anyString(), anyString());
        mvc.perform(post("/api/xmids/gate").contentType("application/json")
                .content(request().put("FCAL", "20261124100000").toString()))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.success").value(false));
    }
}
