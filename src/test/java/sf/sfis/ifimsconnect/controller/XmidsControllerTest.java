package sf.sfis.ifimsconnect.controller;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.io.StringReader;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPathFactory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.xml.sax.InputSource;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import sf.sfis.ifimsconnect.MQArtemisProducer;
import sf.sfis.ifimsconnect.service.XmidsBeltService;

class XmidsControllerTest {
    private static final String PATH = "/api/xmids/belt";
    private MQArtemisProducer producer;
    private MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();

    @BeforeEach void setup() {
        producer = mock(MQArtemisProducer.class);
        mvc = MockMvcBuilders.standaloneSetup(new XmidsController(new XmidsBeltService(producer), new sf.sfis.ifimsconnect.service.XmidsGateService(producer), new sf.sfis.ifimsconnect.service.XmidsCounterService(producer))).build();
    }

    private ObjectNode request() {
        return json.createObjectNode().put("URNO", "1007936397").put("ADID", "A").put("HOPO", "BKK")
                .put("STDT", "20261124090000").put("CSGN", "THA917");
    }

    @Test void mapsEachChangedFieldOnlyWithCorrectBeltAndRequiredIdentity() throws Exception {
        for (String field : List.of("BAS1", "BAS2", "BAE1", "BAE2")) {
            var body = request().put("BLT" + field.charAt(3), "0" + field.charAt(3))
                    .put(field, "20261124103000");
            mvc.perform(post(PATH).contentType("application/json").content(body.toString()))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
            var xml = ArgumentCaptor.forClass(String.class);
            verify(producer).sendMessage(eq("AOS_XMIDS_IN_BKK"), eq("BKK"), xml.capture());
            assertThat(xpath(xml.getValue(), "string(//*[local-name()='originator'])")).isEqualTo("XMIDS");
            assertThat(xpath(xml.getValue(), "string(//*[local-name()='message-type'])")).isEqualTo("UPDATE");
            assertThat(xpath(xml.getValue(), "string(//*[local-name()='confirm-type'])")).isEqualTo("NACK");
            assertThat(xpath(xml.getValue(), "string(//pa_idseq)")).isEqualTo("1007936397");
            assertThat(xpath(xml.getValue(), "count(//pa_idseq)")).isEqualTo("1");
            assertThat(xpath(xml.getValue(), "string(//pa_sibt)")).isEqualTo("2026-11-24T09:00:00Z");
            assertThat(xpath(xml.getValue(), "string(//pa_callsign)")).isEqualTo("THA917");
            assertThat(xpath(xml.getValue(), "count(//pl_departure)")).isEqualTo("0");
            assertThat(xpath(xml.getValue(), "count(//pl_baggagebelt)")).isEqualTo("1");
            assertThat(xpath(xml.getValue(), "string(//pbb_rbb_baggagebelt)")).isEqualTo("0" + field.charAt(3));
            String changed = field.startsWith("BAS") ? "pbb_firstbag" : "pbb_lastbag";
            String absent = field.startsWith("BAS") ? "pbb_lastbag" : "pbb_firstbag";
            assertThat(xpath(xml.getValue(), "string(//" + changed + ")")).isEqualTo("2026-11-24T10:30:00Z");
            assertThat(xpath(xml.getValue(), "count(//" + absent + ")")).isEqualTo("0");
            clearInvocations(producer);
        }
    }

    @Test void groupsFirstAndLastTimesByBeltAndConvertsOffsetsToUtc() throws Exception {
        var body = request().put("BLT1", "01").put("BLT2", "02")
                .put("BAS1", "2026-11-24T17:30:00+07:00").put("BAE1", "20261124104500")
                .put("BAE2", "20261124110000");
        mvc.perform(post(PATH).contentType("application/json").content(body.toString())).andExpect(status().isOk());
        var xml = ArgumentCaptor.forClass(String.class);
        verify(producer).sendMessage(eq("AOS_XMIDS_IN_BKK"), eq("BKK"), xml.capture());
        assertThat(xpath(xml.getValue(), "count(//pl_baggagebelt)")).isEqualTo("2");
        assertThat(xpath(xml.getValue(), "string(//pl_baggagebelt[pbb_rbb_baggagebelt='01']/pbb_firstbag)"))
                .isEqualTo("2026-11-24T10:30:00Z");
        assertThat(xpath(xml.getValue(), "count(//pl_baggagebelt[pbb_rbb_baggagebelt='02']/pbb_firstbag)"))
                .isEqualTo("0");
    }

    @Test void rejectsMissingIdentityAndMissingBeltAndInvalidValuesWithoutSending() throws Exception {
        for (String field : List.of("URNO", "ADID", "STDT", "CSGN", "BLT1", "HOPO")) {
            var body = request().put("BLT1", "01").put("BAS1", "20261124103000");
            body.remove(field);
            mvc.perform(post(PATH).contentType("application/json").content(body.toString()))
                    .andExpect(status().isBadRequest());
        }
        for (String field : List.of("BAS1", "BAS2", "BAE1", "BAE2")) {
            var body = request().put("BLT1", "01").put("BLT2", "02").put(field, "20260230120000");
            mvc.perform(post(PATH).contentType("application/json").content(body.toString()))
                    .andExpect(status().isBadRequest());
        }
        for (var body : List.of(request(), request().put("ADID", "D").put("BLT1", "01").put("BAS1", "20261124103000"),
                request().put("BLT1", "HOLD").put("BAS1", "20261124103000"),
                request().put("BLT1", "01").put("BAS1", ""))) {
            mvc.perform(post(PATH).contentType("application/json").content(body.toString()))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(producer);
    }

    @Test void routesByNormalizedAirportInBothHeaderAndQueue() throws Exception {
        for (String hopo : List.of("DMK", "CNX", "CEI", "HKT", "HDY", " cnx ")) {
            var body = request().put("HOPO", hopo).put("BLT1", "01").put("BAS1", "20261124103000");
            mvc.perform(post(PATH).contentType("application/json").content(body.toString())).andExpect(status().isOk());
            String normalized = hopo.trim().toUpperCase(java.util.Locale.ROOT);
            var xml = ArgumentCaptor.forClass(String.class);
            verify(producer).sendMessage(eq("AOS_XMIDS_IN_" + normalized), eq(normalized), xml.capture());
            assertThat(xpath(xml.getValue(), "string(//*[local-name()='station'])")).isEqualTo(normalized);
            clearInvocations(producer);
        }
        for (String invalid : List.of("", "BKK/TEST", "B1K", "VTBS")) {
            mvc.perform(post(PATH).contentType("application/json").content(request().put("HOPO", invalid)
                    .put("BLT1", "01").put("BAS1", "20261124103000").toString())).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(producer);
    }

    @Test void reportsBrokerFailureWithoutSuccessResponse() throws Exception {
        doThrow(new IllegalStateException("Broker down")).when(producer).sendMessage(anyString(), anyString(), anyString());
        mvc.perform(post(PATH).contentType("application/json")
                .content(request().put("BLT2", "02").put("BAE2", "20261124103000").toString()))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.success").value(false));
    }

    @Test void sharedXsltMapsBeltUpdatesWithoutCheckingOriginAndSkipsBlankFields() throws Exception {
        String input = """
            <MSG><MSGSTREAM_IN><INFOBJ_GENERIC>
              <MESSAGEORIGIN>OTHER</MESSAGEORIGIN><TIMESTAMP>20261124100000</TIMESTAMP>
              <HOPO>CNX</HOPO><ADID>A</ADID><URNO>123</URNO><STDT>20261124090000</STDT><CSGN>TEST123</CSGN>
            </INFOBJ_GENERIC><MSGOBJECTS><INFOBJ_FLIGHT>
              <BLT1>01</BLT1><BAS1>20261124103000</BAS1><BAE1> </BAE1>
              <BLT2>02</BLT2><BAS2></BAS2>
            </INFOBJ_FLIGHT></MSGOBJECTS></MSGSTREAM_IN></MSG>
            """;
        String xml = sf.sfis.ifimsconnect.utility.AosInboundTransformer.transform(input, "");
        assertThat(xpath(xml, "string(//*[local-name()='originator'])")).isEqualTo("OTHER");
        assertThat(xpath(xml, "count(//pl_baggagebelt_list)")).isEqualTo("1");
        assertThat(xpath(xml, "count(//pl_baggagebelt)")).isEqualTo("1");
        assertThat(xpath(xml, "string(//pbb_firstbag)")).isEqualTo("2026-11-24T10:30:00Z");
        assertThat(xpath(xml, "count(//pbb_lastbag)")).isEqualTo("0");
        verifyNoInteractions(producer);
    }

    private String xpath(String xml, String expression) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        var doc = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        return XPathFactory.newInstance().newXPath().evaluate(expression, doc);
    }
}
