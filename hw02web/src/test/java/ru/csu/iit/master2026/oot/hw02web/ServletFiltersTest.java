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
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServletFiltersTest {

    private final OrdersServlet servlet =
            new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));

    private Clock fixedClock() {
        return Clock.fixed(
                Instant.parse("2026-12-24T05:00:45Z"),
                ZoneId.of("Asia/Yekaterinburg")
        );
    }

    private MockHttpServletRequest authorizedRequest() {
        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "secret-key");
        return request;
    }

    // RequestIdFilter

    @Test
    void requestIdFilter_берет_id_из_заголовка() throws Exception {
        RequestIdFilter filter = new RequestIdFilter(() -> "generated-id");

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Request-Id", "client-id");

        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, filter).doFilter(request, response);

        assertThat(request.getAttribute("requestId")).isEqualTo("client-id");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("client-id");
    }

    @Test
    void requestIdFilter_генерирует_id_если_заголовка_нет() throws Exception {
        AtomicInteger generated = new AtomicInteger();

        RequestIdFilter filter =
                new RequestIdFilter(() -> "req-" + generated.incrementAndGet());

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, filter).doFilter(request, response);

        assertThat(request.getAttribute("requestId")).isEqualTo("req-1");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-1");
    }

    // ApiKeyFilter

    @Test
    void apiKeyFilter_пропускает_запрос_с_правильным_ключом() throws Exception {
        ApiKeyFilter filter = new ApiKeyFilter(Set.of("secret-key"));

        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, filter)
                .doFilter(authorizedRequest(), response);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString())
                .isEqualTo("ORD-1 PAID 3490.00 руб.");
    }

    @Test
    void apiKeyFilter_отклоняет_запрос_без_ключа() throws Exception {
        ApiKeyFilter filter = new ApiKeyFilter(Set.of("secret-key"));

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, filter).doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
    }

    @Test
    void apiKeyFilter_отклоняет_неизвестный_ключ() throws Exception {
        ApiKeyFilter filter = new ApiKeyFilter(Set.of("secret-key"));

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "wrong-key");

        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, filter).doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
    }

    // RateLimitFilter

    @Test
    void rateLimitFilter_отклоняет_запрос_сверх_лимита() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(fixedClock(), 1);

        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        new MockFilterChain(servlet, filter)
                .doFilter(authorizedRequest(), firstResponse);

        MockHttpServletResponse secondResponse = new MockHttpServletResponse();
        new MockFilterChain(servlet, filter)
                .doFilter(authorizedRequest(), secondResponse);

        assertThat(firstResponse.getStatus()).isEqualTo(200);
        assertThat(secondResponse.getStatus()).isEqualTo(429);
        assertThat(secondResponse.getHeader("Retry-After")).isEqualTo("15");
    }

    @Test
    void rateLimitFilter_считает_лимит_отдельно_для_каждого_ключа()
            throws Exception {
        RateLimitFilter filter = new RateLimitFilter(fixedClock(), 1);

        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        new MockFilterChain(servlet, filter)
                .doFilter(authorizedRequest(), firstResponse);

        MockHttpServletRequest anotherClient =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        anotherClient.addHeader("X-Api-Key", "another-key");

        MockHttpServletResponse secondResponse = new MockHttpServletResponse();
        new MockFilterChain(servlet, filter)
                .doFilter(anotherClient, secondResponse);

        assertThat(firstResponse.getStatus()).isEqualTo(200);
        assertThat(secondResponse.getStatus()).isEqualTo(200);
    }

    // AccessLogFilter

    @Test
    void accessLogFilter_записывает_успешный_ответ() throws Exception {
        List<String> logs = new ArrayList<>();
        AccessLogFilter filter =
                new AccessLogFilter(fixedClock(), logs::add);

        MockHttpServletRequest request = authorizedRequest();
        request.setAttribute("requestId", "req-7");

        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, filter).doFilter(request, response);

        assertThat(logs).containsExactly(
                "10:00:45 GET /orders/ORD-1 200 req-7"
        );
    }

    @Test
    void accessLogFilter_записывает_500_и_пробрасывает_исключение()
            throws Exception {
        List<String> logs = new ArrayList<>();
        AccessLogFilter filter =
                new AccessLogFilter(fixedClock(), logs::add);

        Filter failingFilter = (request, response, chain) -> {
            throw new ServletException("Ошибка обработки");
        };

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.setAttribute("requestId", "req-8");

        MockHttpServletResponse response = new MockHttpServletResponse();

        MockFilterChain chain =
                new MockFilterChain(servlet, filter, failingFilter);

        assertThatThrownBy(() -> chain.doFilter(request, response))
                .isInstanceOf(ServletException.class)
                .hasMessage("Ошибка обработки");

        assertThat(logs).containsExactly(
                "10:00:45 GET /orders/ORD-1 500 req-8"
        );
    }

    @Test
    void accessLogFilter_использует_прочерк_если_id_отсутствует()
            throws Exception {
        List<String> logs = new ArrayList<>();
        AccessLogFilter filter =
                new AccessLogFilter(fixedClock(), logs::add);

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, filter).doFilter(request, response);

        assertThat(logs).containsExactly(
                "10:00:45 GET /orders/ORD-1 200 -"
        );
    }

    // Вся цепочка фильтров

    @Test
    void mockFilterChain_проводит_запрос_через_все_фильтры()
            throws Exception {
        List<String> logs = new ArrayList<>();

        RequestIdFilter requestIdFilter =
                new RequestIdFilter(() -> "req-7");
        AccessLogFilter accessLogFilter =
                new AccessLogFilter(fixedClock(), logs::add);
        ApiKeyFilter apiKeyFilter =
                new ApiKeyFilter(Set.of("secret-key"));
        RateLimitFilter rateLimitFilter =
                new RateLimitFilter(fixedClock(), 5);

        MockHttpServletRequest request = authorizedRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain(
                servlet,
                requestIdFilter,
                accessLogFilter,
                apiKeyFilter,
                rateLimitFilter
        );

        chain.doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-7");
        assertThat(logs).containsExactly(
                "10:00:45 GET /orders/ORD-1 200 req-7"
        );
    }

    // SimpleFilterChain

    @Test
    void simpleFilterChain_вызывает_фильтры_по_порядку()
            throws Exception {
        List<String> trace = new ArrayList<>();

        Filter first = (request, response, chain) -> {
            trace.add("первый до");
            chain.doFilter(request, response);
            trace.add("первый после");
        };

        Filter second = (request, response, chain) -> {
            trace.add("второй до");
            chain.doFilter(request, response);
            trace.add("второй после");
        };

        SimpleFilterChain chain =
                new SimpleFilterChain(List.of(first, second), servlet);

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        chain.doFilter(request, response);

        assertThat(trace).containsExactly(
                "первый до",
                "второй до",
                "второй после",
                "первый после"
        );
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void simpleFilterChain_нельзя_повторно_использовать()
            throws Exception {
        SimpleFilterChain chain =
                new SimpleFilterChain(List.of(), servlet);

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        chain.doFilter(request, response);

        assertThatThrownBy(() -> chain.doFilter(request, response))
                .isInstanceOf(IllegalStateException.class);
    }
}