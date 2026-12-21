package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimpleFilterChainTest {

    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "Заказ №1"));

    @Test
    void пустая_цепочка_сразу_вызывает_сервлет() throws Exception {
        new SimpleFilterChain(List.of(), servlet).doFilter(request, response);

        assertThat(response.getContentAsString()).isEqualTo("Заказ №1");
    }

    @Test
    void фильтры_входят_по_порядку_и_возвращаются_в_обратном() throws Exception {
        List<String> trace = new ArrayList<>();
        Filter first = (req, res, chain) -> {
            trace.add("до 1");
            chain.doFilter(req, res);
            trace.add("после 1");
        };
        Filter second = (req, res, chain) -> {
            trace.add("до 2");
            chain.doFilter(req, res);
            trace.add("после 2");
        };
        HttpServlet endpoint = new HttpServlet() {
            @Override
            protected void doGet(HttpServletRequest req, HttpServletResponse res) {
                trace.add("сервлет");
            }
        };

        new SimpleFilterChain(List.of(first, second), endpoint).doFilter(request, response);

        assertThat(trace).containsExactly("до 1", "до 2", "сервлет", "после 2", "после 1");
    }

    @Test
    void остановка_пропускает_оставшиеся_фильтры_и_сервлет() throws Exception {
        Filter stop = (req, res, chain) -> response.setStatus(401);
        Filter next = (req, res, chain) -> {
            throw new AssertionError("Цепочка должна была остановиться");
        };

        new SimpleFilterChain(List.of(stop, next), servlet).doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEmpty();
    }

    @Test
    void повторный_вызов_после_сервлета_запрещён() throws Exception {
        SimpleFilterChain chain = new SimpleFilterChain(List.of(), servlet);
        chain.doFilter(request, response);

        assertThatThrownBy(() -> chain.doFilter(request, response))
                .isInstanceOf(IllegalStateException.class);
        assertThat(response.getContentAsString()).isEqualTo("Заказ №1");
    }
}
