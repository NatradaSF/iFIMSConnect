package sf.sfis.ifimsconnect.service;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jms.core.JmsTemplate;

import sf.sfis.ifimsconnect.MQArtemisConfig;
import sf.sfis.ifimsconnect.MQArtemisProducer;
import sf.sfis.ifimsconnect.WebClientConfig;

/** Opt-in only: reads Redis HTTP datasets and publishes two real JMS messages. */
@EnabledIfSystemProperty(named = "sawasdee.publish.once", matches = "true")
@ActiveProfiles("sawasdee-one-shot")
@SpringBootTest(classes = SawasdeePublishOnceTest.Config.class, properties = {
        "spring.main.web-application-type=none", "spring.jpa.hibernate.ddl-auto=none",
        "spring.sql.init.mode=never", "spring.jpa.open-in-view=false"})
class SawasdeePublishOnceTest {
    // No component scan, scheduling or listeners; no Oracle connection.
    @Configuration
    @Profile("sawasdee-one-shot")
    @EnableAutoConfiguration(exclude = {org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration.class,
            org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration.class})
    @Import({MQArtemisConfig.class, WebClientConfig.class, SawasdeeRedisClient.class})
    static class Config { }

    @Autowired SawasdeeRedisClient client;
    @Autowired org.springframework.core.env.Environment environment;
    @Autowired @Qualifier("artemisJmsTemplate") JmsTemplate jms;

    @Test
    void publishOneSnapshot() throws Exception {
        MQArtemisProducer producer = new MQArtemisProducer(jms) {
            @Override public void sendJsonMessage(String queue, String message) {
                try {
                    Files.createDirectories(Path.of("logs"));
                    Files.writeString(Path.of("logs/" + queue + "-once.json"), message);
                } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
                super.sendJsonMessage(queue, message);
                System.out.println("SAWASDEE_ONCE_SENT queue=" + queue + " bytes="
                        + message.getBytes(java.nio.charset.StandardCharsets.UTF_8).length);
            }
        };
        var service = new SawasdeeScheduledService(client, producer);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "arrivalQueue", environment.getRequiredProperty("sawasdee.arr-queue"));
        org.springframework.test.util.ReflectionTestUtils.setField(service, "departureQueue", environment.getRequiredProperty("sawasdee.dep-queue"));
        service.publishFlights();
    }

    @Test
    @EnabledIfSystemProperty(named = "sawasdee.browse.once", matches = "true")
    void browseSnapshotWithoutConsuming() throws Exception {
        for (String queue : java.util.List.of("AQ_TO_FIDS_AOT_SAWASDEE_A", "AQ_TO_FIDS_AOT_SAWASDEE_D")) {
        String expected = Files.readString(Path.of("logs/" + queue + "-once.json"));
        Boolean found = jms.browse(queue, (session, browser) -> {
            var messages = browser.getEnumeration();
            while (messages.hasMoreElements()) {
                Object candidate = messages.nextElement();
                if (candidate instanceof jakarta.jms.TextMessage text && expected.equals(text.getText())) {
                    System.out.println("SAWASDEE_ONCE_VERIFIED messageId=" + text.getJMSMessageID());
                    return true;
                }
            }
            return false;
        });
        org.assertj.core.api.Assertions.assertThat(found).as("Published snapshot remains in the queue").isTrue();
        }
    }
}
