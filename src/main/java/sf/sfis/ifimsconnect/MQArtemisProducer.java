package sf.sfis.ifimsconnect;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

@Slf4j
@Component
public class MQArtemisProducer {
    private final JmsTemplate jmsTemplate;
    private static final Logger sendLog = LoggerFactory.getLogger("SEND_XML");

    public MQArtemisProducer(@Qualifier("artemisJmsTemplate") JmsTemplate jmsTemplate) {
        this.jmsTemplate = jmsTemplate;
    }

    public void sendJsonMessage(String queue, String message) {
        jmsTemplate.convertAndSend(queue, message);
        log.info("Sent JSON to ActiveMQ [{}], characters={}", queue, message.length());
    }

    /** Sends the converted AOS payload as a TextMessage once its contract is implemented. */
    public void sendFposToAos(String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        jmsTemplate.send("AOS_FPOS_IN", session -> session.createTextMessage(message));
        log.info("Sent FPOS to ActiveMQ [AOS_FPOS_IN], characters={}", message.length());
    }

    public void sendMessage(String queue, String hopo, String message) {
        log.info("Send XML to ActiveMQ [{}]", queue);
        MDC.put("sendKey", hopo + "/send-" + queue);
        try {
            sendLog.info(message);
        } finally {
            MDC.remove("sendKey"); // กัน MDC ค้างใน thread (listener container ใช้ thread ซ้ำ)
        }
        try {
            jmsTemplate.convertAndSend(queue, message);
            if (MDC.get("esbRequestTraceId") != null) {
                sf.sfis.ifimsconnect.utility.EsbRequestLog.write(
                        "activemq_send", "success", hopo, queue, message, null);
            }
        } catch (RuntimeException e) {
            if (MDC.get("esbRequestTraceId") != null) {
                sf.sfis.ifimsconnect.utility.EsbRequestLog.write(
                        "activemq_send", "failure", hopo, queue, message, e);
            }
            throw e;
        }
        // System.out.println("✅ ส่งข้อความ: " + message);
    }
}
