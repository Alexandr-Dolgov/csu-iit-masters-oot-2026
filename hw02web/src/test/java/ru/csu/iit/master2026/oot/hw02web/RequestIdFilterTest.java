package ru.csu.iit.master2026.oot.hw02web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class RequestIdFilterTest {

    @Test
    void номер_из_заголовка_запроса() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Request-Id", "req-7");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        AtomicInteger generated = new AtomicInteger();

        new RequestIdFilter(() -> "req-" + generated.incrementAndGet())
                .doFilter(request, response, chain);

        assertThat(request.getAttribute("requestId")).isEqualTo("req-7");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-7");
        assertThat(generated).hasValue(0);
        assertThat(chain.getRequest()).isSameAs(request);
    }

    @Test
    void номер_от_поставщика_если_заголовка_нет() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        new RequestIdFilter(() -> "req-1").doFilter(request, response, chain);

        assertThat(request.getAttribute("requestId")).isEqualTo("req-1");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-1");
        assertThat(chain.getRequest()).isSameAs(request);
    }
}
