package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.Servlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FiltersTest {

    private static final ZoneId CHELYABINSK = ZoneId.of("Asia/Yekaterinburg");

    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));

    private static final class MutableClock extends Clock {
        private Instant now;

        private MutableClock(String isoDateTime) {
            this.now = Instant.parse(isoDateTime);
        }

        void set(String isoDateTime) {
            this.now = Instant.parse(isoDateTime);
        }

        @Override
        public ZoneId getZone() {
            return CHELYABINSK;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(now, zone);
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Test
    void RequestIdFilter_генерирует_id_если_заголовка_нет_и_кладёт_в_атрибут_и_ответ()
            throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        RequestIdFilter filter = new RequestIdFilter(() -> "req-1");

        new MockFilterChain(servlet, filter).doFilter(request, response);

        assertThat(request.getAttribute("requestId")).isEqualTo("req-1");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-1");
    }

    @Test
    void RequestIdFilter_переиспользует_существующий_X_Request_Id()
            throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Request-Id", "client-42");
        MockHttpServletResponse response = new MockHttpServletResponse();
        RequestIdFilter filter = new RequestIdFilter(() -> "generated-should-not-be-used");

        new MockFilterChain(servlet, filter).doFilter(request, response);

        assertThat(request.getAttribute("requestId")).isEqualTo("client-42");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("client-42");
    }

    @Test
    void ApiKeyFilter_возвращает_401_и_не_вызывает_сервлет_без_валидного_ключа()
            throws ServletException, IOException {
        AtomicInteger servletCalls = new AtomicInteger();
        Servlet counting = new HttpServlet() {
            @Override
            protected void doGet(HttpServletRequest req, HttpServletResponse res) {
                servletCalls.incrementAndGet();
            }
        };
        ApiKeyFilter filter = new ApiKeyFilter(Set.of("secret-1"));

        MockHttpServletResponse noKeyRes = new MockHttpServletResponse();
        new MockFilterChain(counting, filter)
                .doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"), noKeyRes);

        assertThat(noKeyRes.getStatus()).isEqualTo(401);
        assertThat(noKeyRes.getContentAsString()).isEqualTo("Нужен ключ API");
        assertThat(servletCalls.get()).isZero();

        MockHttpServletRequest badKeyReq = new MockHttpServletRequest("GET", "/orders/ORD-1");
        badKeyReq.addHeader("X-Api-Key", "wrong");
        MockHttpServletResponse badKeyRes = new MockHttpServletResponse();
        new MockFilterChain(counting, filter).doFilter(badKeyReq, badKeyRes);

        assertThat(badKeyRes.getStatus()).isEqualTo(401);
        assertThat(servletCalls.get()).isZero();
    }

    @Test
    void RateLimitFilter_ограничивает_запросы_в_минуту_и_ставит_Retry_After()
            throws ServletException, IOException {
        MutableClock clock = new MutableClock("2026-12-10T10:00:45+05:00");
        RateLimitFilter filter = new RateLimitFilter(clock, 2);

        for (int i = 0; i < 2; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("GET", "/orders/ORD-1");
            req.addHeader("X-Api-Key", "k1");
            MockHttpServletResponse res = new MockHttpServletResponse();
            new MockFilterChain(servlet, filter).doFilter(req, res);
            assertThat(res.getStatus()).isEqualTo(200);
        }

        // 3-й запрос в ту же минуту — 429, до следующей минуты 15 сек.
        MockHttpServletRequest overReq = new MockHttpServletRequest("GET", "/orders/ORD-1");
        overReq.addHeader("X-Api-Key", "k1");
        MockHttpServletResponse overRes = new MockHttpServletResponse();
        new MockFilterChain(servlet, filter).doFilter(overReq, overRes);

        assertThat(overRes.getStatus()).isEqualTo(429);
        assertThat(overRes.getHeader("Retry-After")).isEqualTo("15");

        // В следующую минуту лимит сбрасывается.
        clock.set("2026-12-10T10:01:00+05:00");
        MockHttpServletRequest nextMinReq = new MockHttpServletRequest("GET", "/orders/ORD-1");
        nextMinReq.addHeader("X-Api-Key", "k1");
        MockHttpServletResponse nextMinRes = new MockHttpServletResponse();
        new MockFilterChain(servlet, filter).doFilter(nextMinReq, nextMinRes);

        assertThat(nextMinRes.getStatus()).isEqualTo(200);
    }

    @Test
    void AccessLogFilter_пишет_строку_лога_и_ставит_прочерк_без_requestId()
            throws ServletException, IOException {
        Clock clock = Clock.fixed(Instant.parse("2026-12-10T10:00:45+05:00"), CHELYABINSK);
        List<String> logs = new ArrayList<>();
        AccessLogFilter filter = new AccessLogFilter(clock, logs::add);

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/orders/ORD-1");
        req.setAttribute("requestId", "req-7");
        new MockFilterChain(servlet, filter).doFilter(req, new MockHttpServletResponse());

        new MockFilterChain(servlet, filter)
                .doFilter(new MockHttpServletRequest("GET", "/orders/ORD-9"), new MockHttpServletResponse());

        assertThat(logs).containsExactly(
                "10:00:45 GET /orders/ORD-1 200 req-7",
                "10:00:45 GET /orders/ORD-9 404 -"
        );
    }

    @Test
    void AccessLogFilter_пишет_500_и_пробрасывает_исключение() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-10T10:00:45+05:00"), CHELYABINSK);
        List<String> logs = new ArrayList<>();
        AccessLogFilter filter = new AccessLogFilter(clock, logs::add);
        Servlet exploding = new HttpServlet() {
            @Override
            protected void doGet(HttpServletRequest req, HttpServletResponse res) {
                throw new IllegalStateException("взрыв");
            }
        };

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/orders/ORD-1");
        req.setAttribute("requestId", "req-9");

        assertThatThrownBy(() ->
                new MockFilterChain(exploding, filter).doFilter(req, new MockHttpServletResponse()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("взрыв");

        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 500 req-9");
    }

    @Test
    void SimpleFilterChain_проводит_все_фильтры_и_запрещает_повторный_вызов()
            throws ServletException, IOException {
        Clock clock = Clock.fixed(Instant.parse("2026-12-10T10:00:45+05:00"), CHELYABINSK);
        List<String> logs = new ArrayList<>();
        List<Filter> filters = List.of(
                new RequestIdFilter(() -> "req-100"),
                new AccessLogFilter(clock, logs::add),
                new ApiKeyFilter(Set.of("key-1")),
                new RateLimitFilter(clock, 10)
        );
        SimpleFilterChain chain = new SimpleFilterChain(filters, servlet);

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/orders/ORD-1");
        req.addHeader("X-Api-Key", "key-1");
        MockHttpServletResponse res = new MockHttpServletResponse();

        chain.doFilter(req, res);

        assertThat(res.getStatus()).isEqualTo(200);
        assertThat(res.getContentAsString()).isEqualTo("ORD-1 PAID 3490.00 руб.");
        assertThat(res.getHeader("X-Request-Id")).isEqualTo("req-100");
        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 200 req-100");

        assertThatThrownBy(() -> chain.doFilter(req, res))
                .isInstanceOf(IllegalStateException.class);
    }
}
