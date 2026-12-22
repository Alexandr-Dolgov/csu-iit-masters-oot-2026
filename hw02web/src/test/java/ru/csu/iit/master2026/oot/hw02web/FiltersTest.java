package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.FilterChain;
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

class FiltersTest {

    private final OrdersServlet servlet =
            new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));

    private final Clock clock = Clock.fixed(
            Instant.parse("2026-12-10T05:00:45Z"),
            ZoneOffset.UTC
    );

    @Test
    void requestId_берёт_заголовок_или_генерирует() throws Exception {
        RequestIdFilter filter = new RequestIdFilter(() -> "generated-1");

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> { });

        assertThat(request.getAttribute("requestId")).isEqualTo("generated-1");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("generated-1");

        MockHttpServletRequest requestWithId =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        requestWithId.addHeader("X-Request-Id", "req-7");
        MockHttpServletResponse responseWithId = new MockHttpServletResponse();

        filter.doFilter(requestWithId, responseWithId, (req, res) -> { });

        assertThat(requestWithId.getAttribute("requestId")).isEqualTo("req-7");
        assertThat(responseWithId.getHeader("X-Request-Id")).isEqualTo("req-7");
    }

    @Test
    void apiKey_без_ключа_возвращает_401_и_не_пропускает_дальше() throws Exception {
        ApiKeyFilter filter = new ApiKeyFilter(Set.of("secret"));
        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        List<String> trace = new ArrayList<>();

        filter.doFilter(request, response, (req, res) -> trace.add("next"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
        assertThat(trace).isEmpty();
    }

    @Test
    void apiKey_с_верным_ключом_пропускает_дальше() throws Exception {
        ApiKeyFilter filter = new ApiKeyFilter(Set.of("secret"));
        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "secret");
        MockHttpServletResponse response = new MockHttpServletResponse();
        List<String> trace = new ArrayList<>();

        filter.doFilter(request, response, (req, res) -> trace.add("next"));

        assertThat(trace).containsExactly("next");
    }

    @Test
    void rateLimit_ограничивает_запросы_по_ключу_и_минуте() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(clock, 2);

        for (int i = 0; i < 2; i++) {
            MockHttpServletRequest request =
                    new MockHttpServletRequest("GET", "/orders/ORD-1");
            request.addHeader("X-Api-Key", "secret");

            filter.doFilter(request, new MockHttpServletResponse(),
                    (req, res) -> { });
        }

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "secret");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
            throw new AssertionError("Цепочка не должна вызываться");
        });

        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isEqualTo("15");
    }

    @Test
    void rateLimit_считает_ключи_независимо() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(clock, 1);

        MockHttpServletRequest first =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        first.addHeader("X-Api-Key", "key-1");
        filter.doFilter(first, new MockHttpServletResponse(), (req, res) -> { });

        MockHttpServletRequest second =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        second.addHeader("X-Api-Key", "key-2");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(second, response, (req, res) -> { });

        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void accessLog_записывает_строку_после_обработки() throws Exception {
        List<String> logs = new ArrayList<>();
        AccessLogFilter filter = new AccessLogFilter(clock, logs::add);

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.setAttribute("requestId", "req-7");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> ((HttpServletResponse) res).setStatus(200));

        assertThat(logs).containsExactly("05:00:45 GET /orders/ORD-1 200 req-7");
    }

    @Test
    void accessLog_при_исключении_пишет_500_и_пробрасывает_исключение() {
        List<String> logs = new ArrayList<>();
        AccessLogFilter filter = new AccessLogFilter(clock, logs::add);

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.setAttribute("requestId", "req-8");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> filter.doFilter(request, response,
                (req, res) -> {
                    throw new ServletException("Ошибка сервлета");
                }))
                .isInstanceOf(ServletException.class)
                .hasMessage("Ошибка сервлета");

        assertThat(response.getStatus()).isEqualTo(500);
        assertThat(logs).containsExactly("05:00:45 GET /orders/ORD-1 500 req-8");
    }

    @Test
    void simpleChain_проводит_запрос_через_фильтры_к_сервлету() throws Exception {
        List<String> trace = new ArrayList<>();

        Filter first = (req, res, chain) -> {
            trace.add("first-before");
            chain.doFilter(req, res);
            trace.add("first-after");
        };

        Filter second = (req, res, chain) -> {
            trace.add("second-before");
            chain.doFilter(req, res);
            trace.add("second-after");
        };

        SimpleFilterChain chain = new SimpleFilterChain(
                List.of(first, second), servlet);

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        chain.doFilter(request, response);

        assertThat(trace).containsExactly(
                "first-before",
                "second-before",
                "second-after",
                "first-after"
        );
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).isEqualTo("ORD-1 PAID 3490.00 руб.");
    }

    @Test
    void simpleChain_повторный_вызов_после_сервлета_запрещён() throws Exception {
        SimpleFilterChain chain = new SimpleFilterChain(List.of(), servlet);

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        chain.doFilter(request, response);

        assertThatThrownBy(() -> chain.doFilter(request, response))
                .isInstanceOf(IllegalStateException.class);
    }
}