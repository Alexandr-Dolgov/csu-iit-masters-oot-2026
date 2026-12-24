package ru.csu.iit.master2026.oot.hw02web;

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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccessLogFilterTest {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-10T05:00:45Z"), ZoneId.of("Asia/Yekaterinburg"));

    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));
    private final List<String> log = new ArrayList<>();
    private final AccessLogFilter accessLog = new AccessLogFilter(CLOCK, log::add);

    @Test
    void после_успеха_пишет_строку_журнала() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, accessLog, new RequestIdFilter(() -> "req-7"))
                .doFilter(request, response);

        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 200 req-7");
    }

    @Test
    void без_requestId_пишет_дефис() throws ServletException, IOException {
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, accessLog)
                .doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"), response);

        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 200 -");
    }

    @Test
    void отказ_401_тоже_попадает_в_журнал() throws ServletException, IOException {
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, accessLog, new ApiKeyFilter(Set.of("secret")))
                .doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"), response);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 401 -");
    }

    @Test
    void исключение_пишет_500_и_пробрасывается() {
        HttpServlet failing = new HttpServlet() {
            @Override
            protected void doGet(HttpServletRequest request, HttpServletResponse response) {
                throw new IllegalStateException("сломался сервлет");
            }
        };
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> new MockFilterChain(failing, accessLog)
                .doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"), response))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("сломался сервлет");
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 500 -");
    }
}
