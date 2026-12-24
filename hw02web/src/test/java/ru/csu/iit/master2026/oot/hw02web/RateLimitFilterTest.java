package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Yekaterinburg");

    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));

    @Test
    void сверх_лимита_429_и_retry_after() throws ServletException, IOException {
        Clock clock = Clock.fixed(Instant.parse("2026-12-10T05:00:45Z"), ZONE);
        RateLimitFilter filter = new RateLimitFilter(clock, 2);

        assertThat(send(filter).getStatus()).isEqualTo(200);
        assertThat(send(filter).getStatus()).isEqualTo(200);

        MockHttpServletResponse rejected = send(filter);
        assertThat(rejected.getStatus()).isEqualTo(429);
        assertThat(rejected.getHeader("Retry-After")).isEqualTo("15");
        assertThat(rejected.getContentAsString()).isEmpty();
    }

    @Test
    void новая_минута_снова_пускает_запросы() throws ServletException, IOException {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-10T05:00:45Z"), ZONE);
        RateLimitFilter filter = new RateLimitFilter(clock, 1);

        assertThat(send(filter).getStatus()).isEqualTo(200);
        assertThat(send(filter).getStatus()).isEqualTo(429);

        clock.setInstant(Instant.parse("2026-12-10T05:01:00Z"));

        assertThat(send(filter).getStatus()).isEqualTo(200);
    }

    @Test
    void разные_ключи_считаются_отдельно() throws ServletException, IOException {
        Clock clock = Clock.fixed(Instant.parse("2026-12-10T05:00:45Z"), ZONE);
        RateLimitFilter filter = new RateLimitFilter(clock, 1);

        assertThat(send(filter, "secret").getStatus()).isEqualTo(200);
        assertThat(send(filter, "other").getStatus()).isEqualTo(200);
        assertThat(send(filter, "secret").getStatus()).isEqualTo(429);
    }

    private MockHttpServletResponse send(RateLimitFilter filter) throws ServletException, IOException {
        return send(filter, "secret");
    }

    private MockHttpServletResponse send(RateLimitFilter filter, String key)
            throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", key);
        MockHttpServletResponse response = new MockHttpServletResponse();
        new MockFilterChain(servlet, filter).doFilter(request, response);
        return response;
    }

    /** Часы, которые в тесте можно перевести на следующую минуту. */
    private static final class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone;

        private MutableClock(Instant instant, ZoneId zone) {
            this.instant = instant;
            this.zone = zone;
        }

        void setInstant(Instant instant) {
            this.instant = instant;
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new MutableClock(instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
