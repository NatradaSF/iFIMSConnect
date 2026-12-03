package sf.sfis.ifimsconnect.service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.ResourcePropertySource;
import static org.assertj.core.api.Assertions.*;

class FidsEchoPropertiesTest {
    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(FidsEchoProperties.class)
    static class Config {}

    @Test void bindsRequiredValuesFromApplicationProperties() throws Exception {
        var source = new ResourcePropertySource("classpath:application.properties");
        new ApplicationContextRunner().withUserConfiguration(Config.class)
                .withInitializer(context -> context.getEnvironment().getPropertySources()
                        .addLast(source))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    var properties = context.getBean(FidsEchoProperties.class);
                    properties.validate();
                    assertThat(properties.getAirports()).containsExactly("BKK", "DMK", "CEI", "CNX", "HDY", "HKT");
                    assertThat(properties.getDatasources()).containsExactly("DEP", "ARR", "COUNTER", "GATE", "BELT");
                    assertThat(properties.getIntervalMs()).isEqualTo(5000);
                    assertThat(properties.getControlResendMs()).isEqualTo(60000);
                    assertThat(properties.getWebsocketUrl()).startsWith("ws");
                });
    }

    @Test void missingConfigurationHasNoFallbackDefaults() {
        var properties = new FidsEchoProperties();
        assertThat(properties.getAirports()).isNull();
        assertThat(properties.getDatasources()).isNull();
        assertThat(properties.getWebsocketUrl()).isNull();
        assertThat(properties.getIntervalMs()).isZero();
        assertThat(properties.getControlResendMs()).isZero();
        assertThatThrownBy(properties::validate).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("fids.echo.airports");
    }
}
