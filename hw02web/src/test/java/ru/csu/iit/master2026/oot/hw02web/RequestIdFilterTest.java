package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RequestIdFilterTest {

    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));
    private final RequestIdFilter filter = new RequestIdFilter(() -> "req-7");

    @Test
    void без_заголовка_берёт_номер_у_поставщика() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, filter).doFilter(request, response);

        assertThat(request.getAttribute("requestId")).isEqualTo("req-7");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-7");
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void свой_заголовок_сохраняется() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Request-Id", "client-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, filter).doFilter(request, response);

        assertThat(request.getAttribute("requestId")).isEqualTo("client-1");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("client-1");
    }
}
