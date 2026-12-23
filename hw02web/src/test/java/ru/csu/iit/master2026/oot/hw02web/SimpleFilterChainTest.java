package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimpleFilterChainTest {

    private static Filter tracing(String name, List<String> trace) {
        return (request, response, chain) -> {
            trace.add(name + " до");
            chain.doFilter(request, response);
            trace.add(name + " после");
        };
    }

    @Test
    void фильтры_идут_по_порядку_и_сервлет_последним() throws Exception {
        List<String> trace = new ArrayList<>();
        Filter first = tracing("1", trace);
        Filter second = tracing("2", trace);
        CountingServlet servlet = new CountingServlet() {
            @Override
            protected void doGet(jakarta.servlet.http.HttpServletRequest request,
                                 jakarta.servlet.http.HttpServletResponse response)
                    throws java.io.IOException, jakarta.servlet.ServletException {
                trace.add("servlet");
                super.doGet(request, response);
            }
        };
        SimpleFilterChain chain = new SimpleFilterChain(List.of(first, second), servlet);

        chain.doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"),
                new MockHttpServletResponse());

        assertThat(trace).containsExactly("1 до", "2 до", "servlet", "2 после", "1 после");
        assertThat(servlet.calls).isEqualTo(1);
    }

    @Test
    void повторный_doFilter_после_сервлета_бросает_IllegalStateException() throws Exception {
        CountingServlet servlet = new CountingServlet();
        SimpleFilterChain chain = new SimpleFilterChain(List.of(), servlet);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        chain.doFilter(request, response);

        assertThatThrownBy(() -> chain.doFilter(request, response))
                .isInstanceOf(IllegalStateException.class);
        assertThat(servlet.calls).isEqualTo(1);
    }
}
