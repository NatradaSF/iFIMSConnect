package sf.sfis.ifimsconnect;

import java.util.function.Consumer;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import sf.sfis.ifimsconnect.utility.FposPermitJson;
import com.fasterxml.jackson.databind.JsonNode;

import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import sf.sfis.ifimsconnect.service.ESBResponseService;

@Slf4j
@Component
public class MQArtemisConsumer {

    @Autowired
    ESBResponseService receiverService;

    @Autowired
    MQArtemisProducer artemisProducer;

    @Autowired
    sf.sfis.ifimsconnect.service.FidsPermitFlightService permitFlightService;

    // Dedicated logger for raw inbound XML payloads → routed to logs/received.log
    // only
    // (additivity=false in logback-spring.xml), keeping bulky XML out of app.log.
    private static final Logger receivedLog = LoggerFactory.getLogger("RECEIVED_XML");

    private void processMessage(Message message, String queueName, String hopo, Consumer<String> handler) {
        try {
            if (!(message instanceof TextMessage text)) {
                throw new IllegalArgumentException("Queue " + queueName + " requires a TextMessage containing XML");
            }
            String xml = text.getText();
            if (xml == null || xml.isBlank()) {
                throw new IllegalArgumentException("XML message from " + queueName + " is empty");
            }
            log.info("Received XML from ActiveMQ [{}]", queueName);
            String previous = MDC.get("recvKey");
            MDC.put("recvKey", hopo + "/receive-" + queueName);
            try {
                receivedLog.info(xml);
            } finally {
                if (previous == null) MDC.remove("recvKey"); else MDC.put("recvKey", previous);
            }
            handler.accept(xml);
        } catch (JMSException e) {
            log.error("Could not read message from ActiveMQ [{}]", queueName, e);
            throw new IllegalStateException("Could not read message from " + queueName, e);
        } catch (RuntimeException e) {
            log.error("Error processing message from ActiveMQ [{}]", queueName, e);
            throw e;
        }
    }

    @JmsListener(destination = "AOS_SUBSCRIBE_PLTURN_OUT_BKK", containerFactory = "artemisContainerFactory")
    public void listenSubscribeTriggerBKK(Message message) {
        processMessage(message, "AOS_SUBSCRIBE_PLTURN_OUT_BKK", "BKK", receiverService::convertXMLtoObject);
    }

    @JmsListener(destination = "AOS_VDGS_OUT_BKK", containerFactory = "artemisContainerFactory")
    public void listenVdgsTriggerBKK(Message message) {
        processMessage(message, "AOS_VDGS_OUT_BKK", "BKK", receiverService::convertXMLtoObject);
    }

    @JmsListener(destination = "AOS_SITA_OUT_BKK", containerFactory = "artemisContainerFactory")
    public void listenSitaTrigger(Message message) {
        processMessage(message, "AOS_SITA_OUT_BKK", "BKK", xml -> receiverService.sendXMLtoESB("UFIS_OTHERS_OUT", "BKK", xml));
    }

    @JmsListener(destination = "AOS_TRIGGER_OUT_BKK", containerFactory = "artemisContainerFactory")
    public void listenTriggerBKK(Message message) {
        processMessage(message, "AOS_TRIGGER_OUT_BKK", "BKK", xml -> receiverService.sendXMLtoESB("UFIS_TRIGGER_OUT", "BKK", xml));
    }

    @JmsListener(destination = "AQ_TO_FIDS_AOT_AOS_TST", containerFactory = "artemisContainerFactory")
    public void listenFidsTriggerBKK(Message message) {
        processMessage(message, "AQ_TO_FIDS_AOT_AOS_TST", "BKK", receiverService::convertXMLtoObject);
    }

    @JmsListener(destination = "AQ_TO_AFTN_AOT_AOS_TST", containerFactory = "artemisContainerFactory")
    public void listenAftnTrigger(Message message) {
        processMessage(message, "AQ_TO_AFTN_AOT_AOS_TST", "BKK", receiverService::convertXMLtoObject);
    }

    /* public void listenSitaTrigger(Message message) {
        processMessage(message, "AQ_TO_SITA_AOT_AOS_TST", "BKK");
    } */

    /*
     * @JmsListener(destination = "AQ_TO_AFTN_AOT_AOS_TST", containerFactory =
     * "artemisContainerFactory")
     * public void listenQueueAftn(Message message) {
     * try {
     * if (message instanceof TextMessage textMessage) {
     * // System.out.println("📥 [AFTN] Received: " + textMessage.getText());
     * receiverService.convertXMLtoObject(textMessage.getText());
     * } else {
     * log.error("Received non-text message");
     * }
     * } catch (Exception e) {
     * e.printStackTrace();
     * }
     * }
     * 
     * @JmsListener(destination = "AQ_TO_SITA_AOT_AOS_TST", containerFactory =
     * "artemisContainerFactory")
     * public void listenQueueSita(Message message) {
     * try {
     * if (message instanceof TextMessage textMessage) {
     * // log.info("📥 [SITA] Received: " + textMessage.getText());
     * receiverService.convertXMLtoObject(textMessage.getText());
     * } else {
     * log.error("Received non-text message");
     * }
     * } catch (Exception e) {
     * e.printStackTrace();
     * }
     * }
     */

    // @JmsListener(destination = "AQ_MQIFINT_UPDATE_AOT_AOS_TST", containerFactory
    // = "artemisContainerFactory")
    // public void listenQueueAsyncUpdate(Message message) {
    // try {
    // if (message instanceof TextMessage textMessage) {
    // System.out.println("📥 [Async UPDATE] Received: " + textMessage.getText());
    // } else {
    // System.out.println("Received non-text message");
    // }
    // } catch (Exception e) {
    // e.printStackTrace();
    // }
    // }

    private static final Logger receivedJsonLog = LoggerFactory.getLogger("RECEIVED_JSON");



    @JmsListener(destination = "AQ_TO_FIDS_AOT_FPOS", containerFactory = "artemisContainerFactory")
    public void listenFposPermit(Message message) throws JMSException, JsonProcessingException {
        if (!(message instanceof TextMessage text)) {
            throw new IllegalArgumentException("FPOS permit requires a TextMessage containing JSON");
        }
        String body = text.getText();
        if (body == null || body.isBlank()) {
            throw new IllegalArgumentException("FPOS permit message is empty");
        }
        receivedJsonLog.info(body);
        FposPermitJson.Response response = FposPermitJson.parse(body);
        var permitVersions = sf.sfis.ifimsconnect.utility.FposPermitMapper.toPermitVersions(response);
        var permitFlights = permitFlightService.match(response, permitVersions);
        log.info("FPOS matched AFTTAB: flights={} urnos={}", permitFlights.size(),
                permitFlights.stream().map(sf.sfis.ifimsconnect.model.FidsPermitFlight::getFlightId).toList());
        for (var version : permitVersions) {
            log.info("FPOS mapped permit version: {}", version);
        }
        if (response.type() != FposPermitJson.Type.NO_DETAIL) {
            prepareFposForAos(response);
        }
        JsonNode root = response.root();
        JsonNode schedule = response.permit();
        if (response.type() == FposPermitJson.Type.NO_DETAIL) {
            log.info("FPOS response without permit: refID={} msgCode={} msgDesc={}",
                    root.path("header").path("refID").asText(), root.path("msg").path("msgCode").asText(),
                    root.path("msg").path("msgDesc").asText());
            return;
        }
        if (response.type() == FposPermitJson.Type.BLOCK) {
            log.info("FPOS BLOCK received: refID={} permitNumber={} validFrom={} validTo={} aircraft={} ports={}",
                    root.path("header").path("refID").asText(), schedule.path("pmtNo").asText(),
                    schedule.path("operDateFr").asText(), schedule.path("operDateTo").asText(),
                    schedule.path("blockAcftLst"), schedule.path("portLst"));
            return;
        }
        JsonNode flights = schedule.path("fltLst");
        log.info("FPOS JSON received: messageId={} refID={} userID={} permitNumber={} flights={} type={} aircraft={}",
                text.getJMSMessageID(), root.path("header").path("refID").asText(),
                root.path("header").path("userID").asText(), schedule.path("pmtNo").asText(), flights.size(), response.type(), schedule.path("acftLst"));
        for (JsonNode flight : flights) {
            log.info("FPOS flight: fltID={} carrierICAO={} fltNo={} validFrom={} validTo={} dop={} route={} refAction={} legs={}",
                    flight.path("fltID").asText(), flight.path("carrierICAO").asText(),
                    flight.path("fltNo").asText(), flight.path("operDateFr").asText(),
                    flight.path("operDateTo").asText(), flight.path("dop").asText(),
                    flight.path("rteICAO").asText(), flight.path("refAction").asText(), flight.path("rteBreak").size());
            int sequence = 0;
            for (JsonNode leg : flight.path("rteBreak")) {
                log.info("FPOS leg: fltID={} sequence={} depICAO={} depIATA={} etdUTC={} depNextDay={} arrICAO={} arrIATA={} etaUTC={} arrNextDay={}",
                        flight.path("fltID").asText(), ++sequence,
                        leg.path("depICAO").asText(), leg.path("depIATA").asText(),
                        leg.path("etdUTC").asText(), leg.path("etdNextday").asText(),
                        leg.path("arrICAO").asText(), leg.path("arrIATA").asText(),
                        leg.path("etaUTC").asText(), leg.path("etaNextday").asText());
            }
        }
    }

    /**
     * Planned flow: AODBApi -> AQ_TO_FIDS_AOT_FPOS -> iFIMSConnect
     * -> convert to the AOS contract -> AOS_FPOS_IN -> AOS.
     * Empty conversion results are skipped until the AOS payload contract is available.
     */
    private void prepareFposForAos(FposPermitJson.Response response) {
        String aosMessage = convertFposToAosMessage(response);
        if (aosMessage == null || aosMessage.isBlank()) {
            return;
        }
        // TODO(FPOS-AOS): Make receive/send transactional and define duplicate handling before enabling delivery.
        artemisProducer.sendFposToAos(aosMessage);
    }

    private String convertFposToAosMessage(FposPermitJson.Response response) {
        // TODO(FPOS-AOS): Map SCHEDULE, NON_SCHEDULE and BLOCK permits to the agreed AOS payload.
        // Do not forward the original FPOS JSON as a substitute for that mapping.
        return "";
    }
}
