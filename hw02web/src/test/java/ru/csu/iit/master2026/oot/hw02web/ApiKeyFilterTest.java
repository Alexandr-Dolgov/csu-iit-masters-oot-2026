package ru.csu.iit.master2026.oot.hw02web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ApiKeyFilterTest {

    private final ApiKeyFilter filter = new ApiKeyFilter(Set.of("secret"));

    @Test
    void верный_ключ_пропускает_дальше() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "secret");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isSameAs(request);
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void без_ключа_401_и_дальше_не_идёт() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void неизвестный_ключ_401_и_дальше_не_идёт() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "other");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
        assertThat(chain.getRequest()).isNull();
    }
}
