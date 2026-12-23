package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.RecordingNotifier;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

@Configuration
@Import(OrderFlowConfig.class)
public class TestConfig {

    @Bean
    @Primary
    public Clock testClock() {
        return Clock.fixed(Instant.parse("2026-12-22T00:00:00Z"), ZoneOffset.UTC);
    }

    @Bean
    @Primary
    public Notifier recordingNotifier() {
        return new RecordingNotifier();
    }
}
