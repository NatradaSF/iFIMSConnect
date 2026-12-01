package sf.sfis.ifimsconnect.service;

import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import sf.sfis.ifimsconnect.MQWebSphereProducer;
import sf.sfis.ifimsconnect.controller.RedisController;
import sf.sfis.ifimsconnect.model.FidsAfttab;
import sf.sfis.ifimsconnect.utility.DateTimeFormatHelper;
import sf.sfis.ifimsconnect.utility.TranformFidsAfttab;

class ESBResponseVdgsRoutingTest {
    @Test void vdgsConvertsFlightButSendsOnlyTriggerForEitherDirectionAndAirport() {
        for (String direction : new String[]{"A", "D"}) for (String airport : new String[]{"BKK", "DMK"}) {
            verifyRoute("vdgs", direction, airport, true);
        }
    }

    @Test void otherOriginsKeepFlightAndRelatedUpdates() {
        for (String direction : new String[]{"A", "D"}) {
            verifyRoute("XMIDS", direction, "BKK", false);
        }
    }

    private void verifyRoute(String origin, String direction, String airport, boolean vdgs) {
        var dates = mock(DateTimeFormatHelper.class);
        when(dates.convertLocalToUTC(anyString())).thenReturn("20261125100000");
        var transform = mock(TranformFidsAfttab.class);
        var flight = new FidsAfttab(); flight.setHopo(airport); flight.setAdid(direction);
        when(transform.convertPlTurntoAfftab(anyString(), eq("UPDATE"), eq(airport), eq(direction), eq(origin)))
                .thenReturn(flight);
        var redis = mock(RedisController.class);
        var producer = mock(MQWebSphereProducer.class);
        var service = spy(new ESBResponseService(dates, transform, mock(FidsAfttabService.class),
                mock(FidsCcatabService.class), mock(FidsGateHistoryService.class), mock(FidsBayHistoryService.class),
                mock(FidsFinalcallHistoryService.class), redis, producer));
        ReflectionTestUtils.setField(service, "webSphereEnabled", true);
        doReturn("<flight/>").when(service).convertFidsAfftabtoEsb(anyString(), any(), same(flight));
        doReturn("<vdgs/>").when(service).convertVdgstoEsb(anyString(), same(flight));
        doNothing().when(service).sendGate(anyString(), same(flight));
        doNothing().when(service).sendBelt(anyString(), same(flight));
        doNothing().when(service).sendCounter(anyString(), same(flight));
        doNothing().when(service).sendAcposition(anyString(), same(flight));
        doNothing().when(service).sendTowing(anyString(), same(flight));
        String xml = """
                <soap-env:Envelope xmlns:soap-env="http://schemas.xmlsoap.org/soap/envelope/"
                        xmlns:aodb="urn:com.tsystems.ac.aodb">
                  <soap-env:Header><aodb:control>
                    <aodb:message-type>UPDATE</aodb:message-type>
                    <aodb:timestamp>2026-11-25T17:00:00</aodb:timestamp>
                    <aodb:station>%s</aodb:station><aodb:originator>%s</aodb:originator>
                  </aodb:control></soap-env:Header>
                  <soap-env:Body><pl_turn/></soap-env:Body>
                </soap-env:Envelope>
                """.formatted(airport, origin);
        service.convertXMLtoObject(xml);
        if (vdgs) {
            verify(service).sendVdgs("20261125100000", flight);
            verify(service).convertFidsAfftabtoEsb("20261125100000", origin, flight);
            verify(service, never()).sendGate(anyString(), any());
            verify(service, never()).sendBelt(anyString(), any());
            verify(service, never()).sendCounter(anyString(), any());
            verify(service, never()).sendAcposition(anyString(), any());
            verify(service, never()).sendTowing(anyString(), any());
        } else {
            verify(service, never()).sendVdgs(anyString(), any());
            verify(service).convertFidsAfftabtoEsb("20261125100000", origin, flight);
            verify(service).sendGate("20261125100000", flight);
            verify(service).sendAcposition("20261125100000", flight);
            verify(service).sendTowing("20261125100000", flight);
            if ("A".equals(direction)) verify(service).sendBelt("20261125100000", flight);
            else verify(service).sendCounter("20261125100000", flight);
        }
        String queue = (vdgs ? "UFIS_TRIGGER_OUT_" : "UFIS_FLIGHT_OUT_") + airport;
        String payload = vdgs ? "<vdgs/>" : "<flight/>";
        if ("BKK".equals(airport)) verify(producer).sendToMachine1(queue, airport, payload);
        else verify(producer).sendToMachine2(queue, airport, payload);
        verifyNoMoreInteractions(producer);
        verify(redis).saveData(airport);
    }
}
