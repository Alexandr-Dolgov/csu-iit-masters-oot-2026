package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimpleFilterChainTest {

    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));

    @Test
    void запрос_проходит_фильтры_и_доходит_до_сервлета() throws ServletException, IOException {
        List<String> trace = new ArrayList<>();
        Filter tracing = (request, response, chain) -> {
            trace.add("до");
            chain.doFilter(request, response);
            trace.add("после");
        };
        MockHttpServletResponse response = new MockHttpServletResponse();

        new SimpleFilterChain(List.of(tracing), servlet)
                .doFilter(orderRequest(), response);

        assertThat(trace).containsExactly("до", "после");
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).isEqualTo("ORD-1 PAID 3490.00 руб.");
    }

    @Test
    void без_фильтров_запрос_сразу_у_сервлета() throws ServletException, IOException {
        MockHttpServletResponse response = new MockHttpServletResponse();

        new SimpleFilterChain(List.of(), servlet).doFilter(orderRequest(), response);

        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void фильтр_обрывает_цепочку_сервлет_не_вызван() throws ServletException, IOException {
        MockHttpServletRequest request = orderRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        new SimpleFilterChain(List.of(new ApiKeyFilter(Set.of("secret"))), servlet)
                .doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
    }

    @Test
    void повторный_doFilter_после_сервлета_запрещён() throws ServletException, IOException {
        SimpleFilterChain chain = new SimpleFilterChain(List.of(), servlet);
        chain.doFilter(orderRequest(), new MockHttpServletResponse());

        assertThatThrownBy(() -> chain.doFilter(orderRequest(), new MockHttpServletResponse()))
                .isInstanceOf(IllegalStateException.class);
    }

    private static MockHttpServletRequest orderRequest() {
        return new MockHttpServletRequest("GET", "/orders/ORD-1");
    }
}
