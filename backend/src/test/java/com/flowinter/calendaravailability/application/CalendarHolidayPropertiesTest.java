package com.flowinter.calendaravailability.application;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.env.PropertiesPropertySource;

import java.time.LocalDate;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

class CalendarHolidayPropertiesTest {

    @Test
    void bindsConfiguredHolidayDatesFromApplicationYaml() {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yml"));

        CalendarHolidayProperties properties = new Binder(
                ConfigurationPropertySources.from(
                        new PropertiesPropertySource("application.yml", Objects.requireNonNull(yaml.getObject()))
                ),
                null,
                ApplicationConversionService.getSharedInstance()
        ).bind("flowinter.calendar", CalendarHolidayProperties.class)
                .orElseThrow(() -> new AssertionError("Calendar holiday properties were not bound"));

        assertThat(properties.holidayDates()).containsExactly(
                LocalDate.parse("2026-08-15"),
                LocalDate.parse("2026-08-17"),
                LocalDate.parse("2026-09-24"),
                LocalDate.parse("2026-09-25"),
                LocalDate.parse("2026-09-26"),
                LocalDate.parse("2026-10-03"),
                LocalDate.parse("2026-10-05"),
                LocalDate.parse("2026-10-09"),
                LocalDate.parse("2026-12-25")
        );
    }
}
