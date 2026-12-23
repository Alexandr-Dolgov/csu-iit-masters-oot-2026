package ru.csu.iit.master2026.oot.hw02web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccessLogFilterTest {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-21T05:00:45Z"),
            ZoneId.of("Asia/Yekaterinburg"));

    @Test
    void пишет_строку_после_обработки_с_номером_запроса() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.setAttribute("requestId", "req-7");
        MockHttpServletResponse response = new MockHttpServletResponse();
        List<String> log = new ArrayList<>();

        new AccessLogFilter(CLOCK, log::add).doFilter(request, response, (req, res) -> {
            ((MockHttpServletResponse) res).setStatus(200);
        });

        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 200 req-7");
    }

    @Test
    void без_номера_запроса_пишет_прочерк() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        List<String> log = new ArrayList<>();

        new AccessLogFilter(CLOCK, log::add).doFilter(request, response, (req, res) -> {
            ((MockHttpServletResponse) res).setStatus(404);
        });

        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 404 -");
    }

    @Test
    void при_исключении_ставит_500_пишет_журнал_и_пробрасывает() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        List<String> log = new ArrayList<>();
        IllegalStateException failure = new IllegalStateException("сбой");

        assertThatThrownBy(() -> new AccessLogFilter(CLOCK, log::add)
                .doFilter(request, response, (req, res) -> {
                    throw failure;
                }))
                .isSameAs(failure);

        assertThat(response.getStatus()).isEqualTo(500);
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 500 -");
    }
}
