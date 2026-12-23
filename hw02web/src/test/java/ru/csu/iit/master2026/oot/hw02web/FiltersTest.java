package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Каждый фильтр отдельно. {@code chain.getRequest() == null} — дальше по цепочке запрос не ушёл. */
class FiltersTest {

    private final MutableClock clock = new MutableClock("10:00:45");
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final MockFilterChain chain = new MockFilterChain();
    private final List<String> log = new ArrayList<>();

    @Test
    void номер_запроса_берётся_из_заголовка() throws Exception {
        request.addHeader("X-Request-Id", "from-client");

        new RequestIdFilter(() -> "req-7").doFilter(request, response, chain);

        assertThat(request.getAttribute("requestId")).isEqualTo("from-client");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("from-client");
        assertThat(chain.getRequest()).isSameAs(request);
    }

    @Test
    void без_заголовка_номер_выдаёт_поставщик() throws Exception {
        new RequestIdFilter(() -> "req-7").doFilter(request, response, chain);

        assertThat(request.getAttribute("requestId")).isEqualTo("req-7");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-7");
    }

    @Test
    void без_ключа_401_и_дальше_не_идёт() throws Exception {
        new ApiKeyFilter(Set.of("secret")).doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void неизвестный_ключ_401() throws Exception {
        request.addHeader("X-Api-Key", "чужой");

        new ApiKeyFilter(Set.of("secret")).doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void известный_ключ_проходит() throws Exception {
        request.addHeader("X-Api-Key", "secret");

        new ApiKeyFilter(Set.of("secret")).doFilter(request, response, chain);

        assertThat(chain.getRequest()).isSameAs(request);
    }

    @Test
    void сверх_лимита_429_и_секунды_до_новой_минуты() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(clock, 2);

        assertThat(limited(filter, "a").getStatus()).isEqualTo(200);
        assertThat(limited(filter, "a").getStatus()).isEqualTo(200);
        MockHttpServletResponse third = limited(filter, "a");

        assertThat(third.getStatus()).isEqualTo(429);
        assertThat(third.getHeader("Retry-After")).isEqualTo("15");
    }

    @Test
    void лимит_у_каждого_ключа_свой() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(clock, 1);

        limited(filter, "a");

        assertThat(limited(filter, "b").getStatus()).isEqualTo(200);
        assertThat(limited(filter, "a").getStatus()).isEqualTo(429);
    }

    @Test
    void минута_календарная_в_00_секунд_счёт_заново() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(clock, 1);
        clock.set("10:00:59");
        limited(filter, "a");
        assertThat(limited(filter, "a").getHeader("Retry-After")).isEqualTo("1");

        clock.set("10:01:00");

        assertThat(limited(filter, "a").getStatus()).isEqualTo(200);
        assertThat(limited(filter, "a").getHeader("Retry-After")).isEqualTo("60");
    }

    @Test
    void журнал_пишет_статус_после_обработки() throws Exception {
        request.setAttribute("requestId", "req-7");
        MockFilterChain notFound = new MockFilterChain(new OrdersServlet(java.util.Map.of()));

        new AccessLogFilter(clock, log::add).doFilter(request, response, notFound);

        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 404 req-7");
    }

    @Test
    void журнал_без_номера_запроса_пишет_прочерк() throws Exception {
        new AccessLogFilter(clock, log::add).doFilter(request, response, chain);

        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 200 -");
    }

    @Test
    void исключение_в_журнале_500_и_летит_дальше() {
        ServletException failure = new ServletException("сервлет упал");

        assertThatThrownBy(() -> new AccessLogFilter(clock, log::add).doFilter(request, response, (req, res) -> {
            throw failure;
        })).isSameAs(failure);

        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 500 -");
    }

    private static MockHttpServletResponse limited(RateLimitFilter filter, String key) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", key);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        assertThat(chain.getRequest() == null).isEqualTo(response.getStatus() == 429);
        return response;
    }
}
