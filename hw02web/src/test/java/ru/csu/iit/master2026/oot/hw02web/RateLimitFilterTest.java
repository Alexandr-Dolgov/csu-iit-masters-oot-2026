package ru.csu.iit.master2026.oot.hw02web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTest {

    private final TestClock clock = new TestClock();
    private final RateLimitFilter filter = new RateLimitFilter(clock, 2);

    @Test
    void третий_запрос_останавливается_до_следующей_минуты() throws Exception {
        assertThat(send("a").getStatus()).isEqualTo(200);
        assertThat(send("a").getStatus()).isEqualTo(200);

        MockHttpServletResponse rejected = send("a");

        assertThat(rejected.getStatus()).isEqualTo(429);
        assertThat(rejected.getHeader("Retry-After")).isEqualTo("15");
    }

    @Test
    void у_каждого_ключа_свой_лимит() throws Exception {
        send("a");
        send("a");
        assertThat(send("b").getStatus()).isEqualTo(200);
        assertThat(send("a").getStatus()).isEqualTo(429);
    }

    @Test
    void в_начале_календарной_минуты_лимит_обновляется() throws Exception {
        send("a");
        send("a");
        clock.set("2026-12-10T10:00:59Z");
        assertThat(send("a").getHeader("Retry-After")).isEqualTo("1");

        clock.set("2026-12-10T10:01:00Z");
        assertThat(send("a").getStatus()).isEqualTo(200);
        assertThat(send("a").getStatus()).isEqualTo(200);
        assertThat(send("a").getHeader("Retry-After")).isEqualTo("60");
    }

    @Test
    void одновременные_запросы_делят_один_лимит() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(8)) {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < 16; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return send("a").getStatus();
                }));
            }
            start.countDown();

            int accepted = 0;
            for (Future<Integer> result : results) {
                if (result.get() == 200) {
                    accepted++;
                }
            }
            assertThat(accepted).isEqualTo(2);
        }
    }

    private MockHttpServletResponse send(String key) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", key);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        if (response.getStatus() == 429) {
            assertThat(chain.getRequest()).isNull();
        } else {
            assertThat(response.getStatus()).isEqualTo(200);
            assertThat(chain.getRequest()).isSameAs(request);
        }
        return response;
    }

    /** Переключает фиксированные моменты без ожидания реальной смены минуты. */
    private static final class TestClock extends Clock {
        private Clock fixed = Clock.fixed(Instant.parse("2026-12-10T10:00:45Z"), ZoneOffset.UTC);

        void set(String time) {
            fixed = Clock.fixed(Instant.parse(time), ZoneOffset.UTC);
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
