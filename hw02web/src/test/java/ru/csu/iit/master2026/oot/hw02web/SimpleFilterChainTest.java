package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimpleFilterChainTest {

    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));
    private final MutableClock clock = new MutableClock("10:00:45");
    private final List<String> log = new ArrayList<>();
    /** Порядок важен: номер → журнал → ключ → лимит. */
    private final List<Filter> filters = List.of(
            new RequestIdFilter(() -> "req-7"),
            new AccessLogFilter(clock, log::add),
            new ApiKeyFilter(Set.of("secret")),
            new RateLimitFilter(clock, 1));

    @Test
    void фильтры_по_порядку_затем_сервлет() throws Exception {
        List<String> trace = new ArrayList<>();
        MockHttpServletResponse response = new MockHttpServletResponse();

        new SimpleFilterChain(List.of(tracing(trace, "1"), tracing(trace, "2")), servlet)
                .doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"), response);

        assertThat(trace).containsExactly("до 1", "до 2", "после 2", "после 1");
        assertThat(response.getContentAsString()).isEqualTo("ORD-1 PAID 3490.00 руб.");
    }

    @Test
    void без_фильтров_сразу_сервлет() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        new SimpleFilterChain(List.of(), servlet)
                .doFilter(new MockHttpServletRequest("GET", "/orders/ORD-9"), response);

        assertThat(response.getStatus()).isEqualTo(404);
    }

    @Test
    void одна_цепочка_один_запрос() throws Exception {
        SimpleFilterChain chain = new SimpleFilterChain(List.of(tracing(new ArrayList<>(), "1")), servlet);
        chain.doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"), new MockHttpServletResponse());

        assertThatThrownBy(() -> chain.doFilter(
                new MockHttpServletRequest("GET", "/orders/ORD-1"), new MockHttpServletResponse()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void все_четыре_звена_вместе_отказы_тоже_в_журнале() throws Exception {
        assertThat(get(null).getStatus()).isEqualTo(401);
        assertThat(get("secret").getStatus()).isEqualTo(200);
        assertThat(get("secret").getStatus()).isEqualTo(429);

        assertThat(log).containsExactly(
                "10:00:45 GET /orders/ORD-1 401 req-7",
                "10:00:45 GET /orders/ORD-1 200 req-7",
                "10:00:45 GET /orders/ORD-1 429 req-7");
    }

    /** На каждый запрос — новая цепочка из тех же фильтров, как в Tomcat. */
    private MockHttpServletResponse get(String key) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        if (key != null) {
            request.addHeader("X-Api-Key", key);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SimpleFilterChain(filters, servlet).doFilter(request, response);
        return response;
    }

    private static Filter tracing(List<String> trace, String name) {
        return (request, response, chain) -> {
            trace.add("до " + name);
            chain.doFilter(request, response);
            trace.add("после " + name);
        };
    }
}
