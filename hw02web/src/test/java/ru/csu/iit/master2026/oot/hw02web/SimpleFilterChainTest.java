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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimpleFilterChainTest {

    @Test
    void фильтры_идут_по_порядку_и_окружают_сервлет() throws Exception {
        List<String> trace = new ArrayList<>();
        Filter first = (req, res, chain) -> {
            trace.add("первый до");
            chain.doFilter(req, res);
            trace.add("первый после");
        };
        Filter second = (req, res, chain) -> {
            trace.add("второй до");
            chain.doFilter(req, res);
            trace.add("второй после");
        };
        HttpServlet servlet = new HttpServlet() {
            @Override
            protected void service(HttpServletRequest req, HttpServletResponse resp) {
                trace.add("сервлет");
                resp.setStatus(200);
            }
        };
        MockHttpServletResponse response = new MockHttpServletResponse();

        new SimpleFilterChain(List.of(first, second), servlet)
                .doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"), response);

        assertThat(trace).containsExactly(
                "первый до", "второй до", "сервлет", "второй после", "первый после");
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void повторный_проход_после_сервлета_запрещён() throws Exception {
        List<String> trace = new ArrayList<>();
        HttpServlet servlet = new HttpServlet() {
            @Override
            protected void service(HttpServletRequest req, HttpServletResponse resp) {
                trace.add("сервлет");
            }
        };
        SimpleFilterChain chain = new SimpleFilterChain(List.of(), servlet);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        chain.doFilter(request, response);

        assertThatThrownBy(() -> chain.doFilter(request, response))
                .isInstanceOf(IllegalStateException.class);
        assertThat(trace).containsExactly("сервлет");
    }
}
