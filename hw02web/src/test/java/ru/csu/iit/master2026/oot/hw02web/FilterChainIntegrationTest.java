package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FilterChainIntegrationTest {

    private static final String PATH = "/orders/ORD-1";
    private static final String ORDER = "ORD-1 PAID 3490.00 руб.";
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-10T05:00:45Z"), ZoneOffset.ofHours(5));
    private final List<String> logs = new ArrayList<>();
    private int nextId;
    private final List<Filter> filters = List.of(
            new RequestIdFilter(() -> "req-" + ++nextId),
            new AccessLogFilter(clock, logs::add),
            new ApiKeyFilter(Set.of("key-1", "key-2")),
            new RateLimitFilter(clock, 1));
    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", ORDER));

    @Test
    void заказ_возвращается_с_номером_запроса_клиента() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", PATH);
        request.addHeader("X-Api-Key", "key-1");
        request.addHeader("X-Request-Id", "client-7");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new SimpleFilterChain(filters, servlet).doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).isEqualTo(ORDER);
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("client-7");
        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 200 client-7");
    }

    @Test
    void неизвестный_заказ_попадает_в_журнал_со_статусом_404() throws Exception {
        MockHttpServletResponse response = get("/orders/ORD-9", "key-1");

        assertThat(response.getStatus()).isEqualTo(404);
        assertThat(response.getContentAsString()).isEqualTo("Заказ не найден");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-1");
        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-9 404 req-1");
    }

    @Test
    void без_ключа_запрос_получает_номер_и_запись_в_журнале() throws Exception {
        MockHttpServletResponse response = get(PATH, null);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-1");
        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 401 req-1");
    }

    @Test
    void повторный_неверный_ключ_отклоняется_до_проверки_лимита() throws Exception {
        assertThat(get(PATH, "unknown").getStatus()).isEqualTo(401);
        MockHttpServletResponse response = get(PATH, "unknown");

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getHeader("Retry-After")).isNull();
        assertThat(logs).containsExactly(
                "10:00:45 GET /orders/ORD-1 401 req-1",
                "10:00:45 GET /orders/ORD-1 401 req-2");
    }

    @Test
    void лимит_сохраняется_между_цепочками_и_не_мешает_другому_ключу() throws Exception {
        assertThat(get(PATH, "key-1").getStatus()).isEqualTo(200);
        MockHttpServletResponse rejected = get(PATH, "key-1");

        assertThat(rejected.getStatus()).isEqualTo(429);
        assertThat(rejected.getHeader("Retry-After")).isEqualTo("15");
        assertThat(rejected.getHeader("X-Request-Id")).isEqualTo("req-2");
        assertThat(rejected.getContentAsString()).isEmpty();
        assertThat(get(PATH, "key-2").getContentAsString()).isEqualTo(ORDER);
        assertThat(logs).containsExactly(
                "10:00:45 GET /orders/ORD-1 200 req-1",
                "10:00:45 GET /orders/ORD-1 429 req-2",
                "10:00:45 GET /orders/ORD-1 200 req-3");
    }

    @Test
    void ошибка_сервлета_проходит_через_всю_цепочку_и_записывается_как_500() {
        IOException failure = new IOException("Ошибка чтения заказа");
        OrdersServlet failing = new OrdersServlet(Map.of()) {
            @Override
            protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
                throw failure;
            }
        };
        MockHttpServletRequest request = new MockHttpServletRequest("GET", PATH);
        request.addHeader("X-Api-Key", "key-1");
        SimpleFilterChain chain = new SimpleFilterChain(filters, failing);

        assertThatThrownBy(() -> chain.doFilter(request, new MockHttpServletResponse())).isSameAs(failure);
        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 500 req-1");
    }

    private MockHttpServletResponse get(String path, String key) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        if (key != null) {
            request.addHeader("X-Api-Key", key);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SimpleFilterChain(filters, servlet).doFilter(request, response);
        return response;
    }
}
