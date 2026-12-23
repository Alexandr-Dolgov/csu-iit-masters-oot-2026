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

    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final List<String> logs = new ArrayList<>();
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-10T05:00:45Z"), ZoneOffset.ofHours(5));
    private final AccessLogFilter filter = new AccessLogFilter(clock, logs::add);

    @Test
    void успешный_запрос_с_идентификатором() throws Exception {
        request.setAttribute("requestId", "req-7");

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 200 req-7");
    }

    @Test
    void запись_появляется_после_обработки_с_итоговым_статусом() throws Exception {
        request.setMethod("POST");
        request.setRequestURI("/orders");

        filter.doFilter(request, response, (req, res) -> {
            assertThat(logs).isEmpty();
            response.setStatus(401);
        });

        assertThat(logs).containsExactly("10:00:45 POST /orders 401 -");
    }

    @Test
    void исключение_записывается_как_500_и_пробрасывается() {
        ServletException failure = new ServletException("Ошибка сервлета");

        assertThatThrownBy(() -> filter.doFilter(request, response, (req, res) -> {
            response.setStatus(404);
            throw failure;
        })).isSameAs(failure);

        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 500 -");
    }
}
