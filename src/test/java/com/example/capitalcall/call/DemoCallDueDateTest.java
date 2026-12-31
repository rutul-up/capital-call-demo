package com.example.capitalcall.call;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.capitalcall.CapitalCallApplication;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

/** Starts the app on its own database, so the time zone here can't affect other tests. */
class DemoCallDueDateTest {

    /** At any time of day, at least one of these zones has a different date from New York. */
    @ParameterizedTest
    @ValueSource(strings = {"Pacific/Kiritimati", "Etc/GMT+12"})
    void demoDueDatesCountFromTheNewYorkDateWhateverTheServerTimeZone(String serverZone) {
        LocalDate startup = LocalDate.now(ZoneId.of("America/New_York"));

        try (ConfigurableApplicationContext app = new SpringApplicationBuilder(CapitalCallApplication.class)
                .web(WebApplicationType.NONE)
                .run("--spring.datasource.url=jdbc:h2:mem:duedates;TIME ZONE=" + serverZone)) {
            assertThat(app.getBean(JdbcTemplate.class)
                    .queryForList("select due_date from capital_call order by id", LocalDate.class))
                    .containsExactly(startup.minusDays(60), startup.plusDays(30), startup.minusDays(30));
        }
    }
}
