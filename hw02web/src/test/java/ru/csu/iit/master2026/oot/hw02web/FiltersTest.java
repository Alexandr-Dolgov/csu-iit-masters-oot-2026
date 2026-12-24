package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.ServletException;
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

class FiltersTest {

    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));

    @Test
    void RequestIdFilter_берёт_заголовок_если_есть() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Request-Id", "custom-id");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new RequestIdFilter(() -> "generated-id").doFilter(request, response, new MockFilterChain(servlet));

        assertThat(response.getHeader("X-Request-Id")).isEqualTo("custom-id");
        assertThat(request.getAttribute("requestId")).isEqualTo("custom-id");
    }

    @Test
    void RequestIdFilter_генерирует_если_заголовка_нет() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new RequestIdFilter(() -> "generated-id").doFilter(request, response, new MockFilterChain(servlet));

        assertThat(response.getHeader("X-Request-Id")).isEqualTo("generated-id");
    }

    @Test
    void ApiKeyFilter_пропускает_с_правильным_ключом() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "valid-key");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new ApiKeyFilter(Set.of("valid-key")).doFilter(request, response, new MockFilterChain(servlet));

        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void ApiKeyFilter_возвращает_401_без_ключа() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new ApiKeyFilter(Set.of("valid-key")).doFilter(request, response, new MockFilterChain(servlet));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
    }

    @Test
    void AccessLogFilter_пишет_лог_после_запроса() throws ServletException, IOException {
        List<String> logs = new ArrayList<>();
        Clock clock = Clock.fixed(Instant.parse("2026-12-10T10:00:45Z"), ZoneId.of("UTC"));

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.setAttribute("requestId", "req-7");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new AccessLogFilter(clock, logs::add).doFilter(request, response, new MockFilterChain(servlet));

        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 200 req-7");
    }

    @Test
    void SimpleFilterChain_выполняет_фильтры_по_порядку() throws ServletException, IOException {
        List<String> trace = new ArrayList<>();

        Filter filter1 = (req, resp, chain) -> {
            trace.add("filter1");
            chain.doFilter(req, resp);
        };
        Filter filter2 = (req, resp, chain) -> {
            trace.add("filter2");
            chain.doFilter(req, resp);
        };

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new SimpleFilterChain(List.of(filter1, filter2), servlet).doFilter(request, response);

        assertThat(trace).containsExactly("filter1", "filter2");
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void SimpleFilterChain_нельзя_выполнить_дважды() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        SimpleFilterChain chain = new SimpleFilterChain(List.of(), servlet);
        chain.doFilter(request, response);

        assertThatThrownBy(() -> chain.doFilter(request, response))
                .isInstanceOf(IllegalStateException.class);
    }
}