package ru.csu.iit.master2026.oot.hw02web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class RequestIdFilterTest {

    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void переданный_номер_используется_без_генерации() throws Exception {
        request.addHeader("X-Request-Id", "client-3");
        RequestIdFilter filter = new RequestIdFilter(() -> {
            throw new AssertionError("Номер уже задан");
        });
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isSameAs(request);
        assertThat(request.getAttribute("requestId")).isEqualTo("client-3");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("client-3");
    }

    @Test
    void новый_номер_доступен_следующему_фильтру() throws Exception {
        RequestIdFilter filter = new RequestIdFilter(() -> "req-7");
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, (req, res) -> {
            assertThat(req.getAttribute("requestId")).isEqualTo("req-7");
            assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-7");
            chain.doFilter(req, res);
        });

        assertThat(chain.getRequest()).isSameAs(request);
    }
}
