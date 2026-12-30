package com.example.capitalcall;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class PortConfigTest {

    private final ApplicationContextRunner config = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer());

    @Test
    void listensOnThePortVariable() {
        config.withPropertyValues("PORT=10000").run(context ->
                assertThat(context.getEnvironment().getProperty("server.port")).isEqualTo("10000"));
    }

    @Test
    void defaultsTo8080() {
        config.run(context ->
                assertThat(context.getEnvironment().getProperty("server.port")).isEqualTo("8080"));
    }
}
