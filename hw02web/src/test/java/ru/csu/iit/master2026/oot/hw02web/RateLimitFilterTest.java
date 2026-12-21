package ru.csu.iit.master2026.oot.hw02web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Yekaterinburg");

    @Test
    void сверх_лимита_429_и_Retry_After_до_следующей_минуты() throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-12-21T05:00:45Z"), ZONE);
        RateLimitFilter filter = new RateLimitFilter(clock, 2);
        AtomicInteger passed = new AtomicInteger();

        for (int i = 0; i < 2; i++) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request("ключ-1"), response, (req, res) -> passed.incrementAndGet());
            assertThat(response.getStatus()).isEqualTo(200);
        }

        MockHttpServletResponse limited = new MockHttpServletResponse();
        filter.doFilter(request("ключ-1"), limited, (req, res) -> passed.incrementAndGet());

        assertThat(limited.getStatus()).isEqualTo(429);
        assertThat(limited.getHeader("Retry-After")).isEqualTo("15");
        assertThat(passed).hasValue(2);
    }

    @Test
    void у_разных_ключей_свой_счётчик() throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-12-21T05:00:45Z"), ZONE);
        RateLimitFilter filter = new RateLimitFilter(clock, 1);

        MockHttpServletResponse first = new MockHttpServletResponse();
        filter.doFilter(request("ключ-1"), first, (req, res) -> { });
        MockHttpServletResponse second = new MockHttpServletResponse();
        filter.doFilter(request("ключ-2"), second, (req, res) -> { });
        MockHttpServletResponse limited = new MockHttpServletResponse();
        filter.doFilter(request("ключ-1"), limited, (req, res) -> { });

        assertThat(first.getStatus()).isEqualTo(200);
        assertThat(second.getStatus()).isEqualTo(200);
        assertThat(limited.getStatus()).isEqualTo(429);
    }

    @Test
    void в_новую_минуту_лимит_сбрасывается() throws Exception {
        SwitchableClock clock = new SwitchableClock(Instant.parse("2026-12-21T05:00:59Z"), ZONE);
        RateLimitFilter filter = new RateLimitFilter(clock, 1);

        MockHttpServletResponse first = new MockHttpServletResponse();
        filter.doFilter(request("ключ-1"), first, (req, res) -> { });
        MockHttpServletResponse limited = new MockHttpServletResponse();
        filter.doFilter(request("ключ-1"), limited, (req, res) -> { });
        assertThat(limited.getHeader("Retry-After")).isEqualTo("1");

        clock.set(Instant.parse("2026-12-21T05:01:00Z"));
        MockHttpServletResponse nextMinute = new MockHttpServletResponse();
        filter.doFilter(request("ключ-1"), nextMinute, (req, res) -> { });

        assertThat(first.getStatus()).isEqualTo(200);
        assertThat(limited.getStatus()).isEqualTo(429);
        assertThat(nextMinute.getStatus()).isEqualTo(200);
    }

    private static MockHttpServletRequest request(String key) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", key);
        return request;
    }

    /** Остановленные часы: время меняет только сам тест, системные часы не читаются. */
    private static final class SwitchableClock extends Clock {

        private Clock fixed;

        SwitchableClock(Instant instant, ZoneId zone) {
            this.fixed = Clock.fixed(instant, zone);
        }

        void set(Instant instant) {
            this.fixed = Clock.fixed(instant, fixed.getZone());
        }

        @Override
        public ZoneId getZone() {
            return fixed.getZone();
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return fixed.withZone(zone);
        }

        @Override
        public Instant instant() {
            return fixed.instant();
        }
    }
}
