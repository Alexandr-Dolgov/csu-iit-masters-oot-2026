package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RequestIdFilterTest {

    @Test
    void номер_из_заголовка_запроса_попадает_в_атрибут_и_ответ() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Request-Id", "req-7");
        MockHttpServletResponse response = new MockHttpServletResponse();
        List<String> trace = new ArrayList<>();

        new RequestIdFilter(() -> "сгенерированный")
                .doFilter(request, response, (req, res) -> trace.add("дальше"));

        assertThat(request.getAttribute("requestId")).isEqualTo("req-7");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-7");
        assertThat(trace).containsExactly("дальше");
    }

    @Test
    void без_заголовка_номер_даёт_поставщик() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain next = (req, res) -> { };

        new RequestIdFilter(() -> "req-42").doFilter(request, response, next);

        assertThat(request.getAttribute("requestId")).isEqualTo("req-42");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-42");
    }
}
