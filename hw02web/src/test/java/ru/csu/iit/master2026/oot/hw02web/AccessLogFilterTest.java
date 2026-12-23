package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccessLogFilterTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-22T10:00:45Z"), ZoneOffset.UTC);

    @Test
    void пишет_строку_после_успешного_ответа() throws Exception {
        List<String> log = new ArrayList<>();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.setAttribute("requestId", "req-7");
        MockHttpServletResponse response = new MockHttpServletResponse();
        CountingServlet servlet = new CountingServlet();

        new AccessLogFilter(clock, log::add)
                .doFilter(request, response, new MockFilterChain(servlet));

        assertThat(servlet.calls).isEqualTo(1);
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 200 req-7");
    }

    @Test
    void без_requestId_пишет_прочерк() throws Exception {
        List<String> log = new ArrayList<>();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-9");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(404);

        new AccessLogFilter(clock, log::add).doFilter(request, response, new MockFilterChain());

        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-9 404 -");
    }

    @Test
    void исключение_даёт_500_и_пробрасывается() {
        List<String> log = new ArrayList<>();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> new AccessLogFilter(clock, log::add)
                .doFilter(request, response, new MockFilterChain(new CountingServlet(true))))
                .isInstanceOf(ServletException.class)
                .hasMessage("boom");

        assertThat(response.getStatus()).isEqualTo(500);
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 500 -");
    }
}
