package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FilterChainTest {

    private static final ZoneOffset ZONE = ZoneOffset.UTC;

    private static Clock fixed() {
        return Clock.fixed(Instant.parse("2026-12-10T10:00:45Z"), ZONE);
    }

    @Test
    void полный_проход_с_заголовками_и_логом() throws ServletException, IOException {
        List<String> logs = new ArrayList<>();
        OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));

        List<Filter> filters = List.of(
                new RequestIdFilter(() -> "req-auto"),
                new AccessLogFilter(fixed(), logs::add),
                new ApiKeyFilter(Set.of("secret")),
                new RateLimitFilter(fixed(), 2)
        );

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/orders/ORD-1");
        req.addHeader("X-Request-Id", "req-7");
        req.addHeader("X-Api-Key", "secret");
        MockHttpServletResponse resp = new MockHttpServletResponse();

        new SimpleFilterChain(filters, servlet).doFilter(req, resp);

        assertThat(resp.getStatus()).isEqualTo(200);
        assertThat(resp.getHeader("X-Request-Id")).isEqualTo("req-7");
        assertThat(req.getAttribute("requestId")).isEqualTo("req-7");
        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 200 req-7");
    }

    @Test
    void без_ключа_401_и_сервлет_не_вызывается() throws ServletException, IOException {
        AtomicInteger servletCalls = new AtomicInteger();
        OrdersServlet servlet = new OrdersServlet(Map.of()) {
            @Override
            protected void doGet(jakarta.servlet.http.HttpServletRequest req,
                                 jakarta.servlet.http.HttpServletResponse resp) throws IOException {
                servletCalls.incrementAndGet();
                super.doGet(req, resp);
            }
        };

        List<String> logs = new ArrayList<>();
        List<Filter> filters = List.of(
                new RequestIdFilter(() -> "req-1"),
                new AccessLogFilter(fixed(), logs::add),
                new ApiKeyFilter(Set.of("secret"))
        );

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse resp = new MockHttpServletResponse();

        new SimpleFilterChain(filters, servlet).doFilter(req, resp);

        assertThat(resp.getStatus()).isEqualTo(401);
        assertThat(resp.getContentAsString()).isEqualTo("Нужен ключ API");
        assertThat(servletCalls).hasValue(0);
        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 401 req-1");
    }

    @Test
    void лимит_запросов_429_и_retry_after() throws ServletException, IOException {
        OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "OK"));
        Clock clock = fixed();
        RateLimitFilter rateLimit = new RateLimitFilter(clock, 1);

        MockHttpServletRequest req1 = new MockHttpServletRequest("GET", "/orders/ORD-1");
        req1.addHeader("X-Api-Key", "k1");
        MockHttpServletResponse resp1 = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(rateLimit), servlet).doFilter(req1, resp1);
        assertThat(resp1.getStatus()).isEqualTo(200);

        MockHttpServletRequest req2 = new MockHttpServletRequest("GET", "/orders/ORD-1");
        req2.addHeader("X-Api-Key", "k1");
        MockHttpServletResponse resp2 = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(rateLimit), servlet).doFilter(req2, resp2);

        assertThat(resp2.getStatus()).isEqualTo(429);
        assertThat(resp2.getHeader("Retry-After")).isEqualTo("15");
    }

    @Test
    void исключение_в_цепочке_логируется_как_500_и_пробрасывается() {
        List<String> logs = new ArrayList<>();
        RuntimeException boom = new IllegalStateException("взрыв");
        Filter failing = (req, resp, chain) -> {
            throw boom;
        };

        List<Filter> filters = List.of(
                new AccessLogFilter(fixed(), logs::add),
                failing
        );

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse resp = new MockHttpServletResponse();

        assertThatThrownBy(() -> new SimpleFilterChain(filters, new OrdersServlet(Map.of())).doFilter(req, resp))
                .isSameAs(boom);
        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 500 -");
    }

    @Test
    void повторный_вызов_завершённой_цепочки_бросает_IllegalStateException() throws ServletException, IOException {
        SimpleFilterChain chain = new SimpleFilterChain(List.of(), new OrdersServlet(Map.of("ORD-1", "OK")));
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse resp = new MockHttpServletResponse();

        chain.doFilter(req, resp);

        assertThatThrownBy(() -> chain.doFilter(req, resp))
                .isInstanceOf(IllegalStateException.class);
    }
}
