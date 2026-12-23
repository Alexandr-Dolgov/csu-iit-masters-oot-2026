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
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimpleFilterChainTest {
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-10T10:00:45Z"), ZoneOffset.UTC);
    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID"));
    private final List<String> log = new ArrayList<>();
    private final List<Filter> filters = List.of(
            new RequestIdFilter(() -> "req-7"),
            new AccessLogFilter(clock, log::add),
            new ApiKeyFilter(Set.of("anna", "boris")),
            new RateLimitFilter(clock, 1));

    private MockHttpServletResponse send(String key) throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        if (key != null) {
            request.addHeader("X-Api-Key", key);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SimpleFilterChain(filters, servlet).doFilter(request, response);
        return response;
    }

    @Test
    void запрос_доходит_до_сервлета_и_попадает_в_журнал() throws ServletException, IOException {
        MockHttpServletResponse response = send("anna");

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).isEqualTo("ORD-1 PAID");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-7");
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 200 req-7");
    }

    @Test
    void переданный_номер_запроса_сохраняется() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Request-Id", "client-5");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, new RequestIdFilter(() -> "req-7")).doFilter(request, response);

        assertThat(request.getAttribute("requestId")).isEqualTo("client-5");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("client-5");
    }

    @Test
    void без_ключа_или_с_неизвестным_ключом_доступ_закрыт() throws ServletException, IOException {
        MockHttpServletResponse response = send(null);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
        assertThat(send("unknown").getStatus()).isEqualTo(401);
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 401 req-7",
                "10:00:45 GET /orders/ORD-1 401 req-7");
    }

    @Test
    void лимит_считается_отдельно_для_каждого_ключа() throws ServletException, IOException {
        assertThat(send("anna").getStatus()).isEqualTo(200);
        MockHttpServletResponse response = send("anna");

        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isEqualTo("15");
        assertThat(log).contains("10:00:45 GET /orders/ORD-1 429 req-7");
        assertThat(send("boris").getStatus()).isEqualTo(200);
    }

    @Test
    void исключение_записывается_в_журнал_и_пробрасывается() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        ServletException error = new ServletException("Ошибка обработки");
        AccessLogFilter filter = new AccessLogFilter(clock, log::add);

        assertThatThrownBy(() -> filter.doFilter(request, new MockHttpServletResponse(),
                (req, res) -> { throw error; })).isSameAs(error);
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 500 -");
    }

    @Test
    void цепочка_не_вызывает_сервлет_дважды() throws ServletException, IOException {
        SimpleFilterChain chain = new SimpleFilterChain(List.of(), servlet);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        chain.doFilter(request, response);

        assertThatThrownBy(() -> chain.doFilter(request, response))
                .isInstanceOf(IllegalStateException.class);
        assertThat(response.getContentAsString()).isEqualTo("ORD-1 PAID");
    }
}
