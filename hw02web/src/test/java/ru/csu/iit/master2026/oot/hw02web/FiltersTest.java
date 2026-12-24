package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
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
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FiltersTest {

    private static Clock testClock() {
        return Clock.fixed(
                Instant.parse("2027-01-01T10:00:45Z"),
                ZoneOffset.UTC
        );
    }

    private static MockHttpServletRequest request(String path) {
        return new MockHttpServletRequest("GET", path);
    }

    private static MockFilterChain emptyServletChain() {
        return new MockFilterChain(new HttpServlet() {
            @Override
            protected void doGet(
                    HttpServletRequest request,
                    HttpServletResponse response
            ) {
                // Запрос дошёл до сервлета; нам болш не надо.
            }
        });
    }

    @Test
    void полный_успешный_проход_через_все_фильтры() throws Exception {
        List<String> logs = new ArrayList<>();
        List<Filter> filters = List.of(
                new RequestIdFilter(() -> "req-7"),
                new AccessLogFilter(testClock(), logs::add),
                new ApiKeyFilter(Set.of("secret")),
                new RateLimitFilter(testClock(), 2)
        );

        OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "Заказ ORD-1 оплачен"));
        SimpleFilterChain chain = new SimpleFilterChain(filters, servlet);

        MockHttpServletRequest request = request("/orders/ORD-1");
        request.addHeader("X-Api-Key", "secret");

        MockHttpServletResponse response = new MockHttpServletResponse();

        chain.doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).isEqualTo("Заказ ORD-1 оплачен");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-7");
        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 200 req-7");
    }

    @Test
    void неверный_api_key_останавливает_цепочку_и_попадает_в_лог() throws Exception {
        List<String> logs = new ArrayList<>();
        List<Filter> filters = List.of(
                new RequestIdFilter(() -> "req-8"),
                new AccessLogFilter(testClock(), logs::add),
                new ApiKeyFilter(Set.of("secret")),
                new RateLimitFilter(testClock(), 2)
        );

        SimpleFilterChain chain = new SimpleFilterChain(filters, new OrdersServlet(Map.of("ORD-1", "Заказ ORD-1")));

        MockHttpServletRequest request = request("/orders/ORD-1");
        request.addHeader("X-Api-Key", "wrong");

        MockHttpServletResponse response = new MockHttpServletResponse();

        chain.doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 401 req-8");
    }

    @Test
    void rate_limit_ограничивает_ключ_и_указывает_время_ожидания() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(testClock(), 1);

        MockHttpServletRequest firstRequest = request("/orders/ORD-1");
        firstRequest.addHeader("X-Api-Key", "key-a");

        MockHttpServletResponse firstResponse = new MockHttpServletResponse();

        filter.doFilter(firstRequest, firstResponse, emptyServletChain());

        MockHttpServletRequest secondRequest = request("/orders/ORD-1");
        secondRequest.addHeader("X-Api-Key", "key-a");

        MockHttpServletResponse secondResponse = new MockHttpServletResponse();

        filter.doFilter(secondRequest, secondResponse, emptyServletChain());

        assertThat(firstResponse.getStatus()).isEqualTo(200);
        assertThat(secondResponse.getStatus()).isEqualTo(429);
        assertThat(secondResponse.getHeader("Retry-After")).isEqualTo("15");
    }

    @Test
    void access_log_пишет_500_и_пробрасывает_исключение() {
        List<String> logs = new ArrayList<>();
        AccessLogFilter filter = new AccessLogFilter(testClock(), logs::add);
        ServletException failure = new ServletException("Ошибка сервлета");

        MockHttpServletRequest request = request("/orders/ORD-1");
        request.setAttribute("requestId", "req-error");

        MockHttpServletResponse response = new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain(new HttpServlet() {
            @Override
            protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException {
                throw failure;
            }
        });

        assertThatThrownBy(() -> filter.doFilter(request, response, chain))
                .isSameAs(failure);

        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 500 req-error");
    }

    @Test
    void simple_filter_chain_идёт_по_порядку_и_запрещает_повторный_вызов() throws Exception {
        List<String> trace = new ArrayList<>();

        Filter first = (request, response, chain) -> {
            trace.add("первый до");
            chain.doFilter(request, response);
            trace.add("первый после");
        };

        Filter second = (request, response, chain) -> {
            trace.add("второй до");
            chain.doFilter(request, response);
            trace.add("второй после");
        };

        HttpServlet servlet = new HttpServlet() {
            @Override
            protected void doGet(HttpServletRequest request, HttpServletResponse response) {
                trace.add("сервлет");
            }
        };

        SimpleFilterChain chain = new SimpleFilterChain(List.of(first, second), servlet);
        MockHttpServletRequest request = request("/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        chain.doFilter(request, response);

        assertThat(trace).containsExactly(
                "первый до",
                "второй до",
                "сервлет",
                "второй после",
                "первый после"
        );

        assertThatThrownBy(() -> chain.doFilter(request, response))
                .isInstanceOf(IllegalStateException.class);
    }
}