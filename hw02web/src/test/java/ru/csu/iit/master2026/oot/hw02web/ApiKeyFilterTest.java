package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ApiKeyFilterTest {

    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));
    private final ApiKeyFilter filter = new ApiKeyFilter(Set.of("secret"));

    @Test
    void известный_ключ_пускает_к_сервлету() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "secret");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, filter).doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).isEqualTo("ORD-1 PAID 3490.00 руб.");
    }

    @Test
    void без_ключа_401_сервлет_не_вызван() throws ServletException, IOException {
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, filter)
                .doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"), response);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
    }

    @Test
    void неизвестный_ключ_401() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "wrong");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MockFilterChain(servlet, filter).doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
    }
}
