package ru.csu.iit.master2026.oot.hw02web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class ApiKeyFilterTest {

    private final ApiKeyFilter filter = new ApiKeyFilter(Set.of("ключ-1", "ключ-2"));

    @Test
    void известный_ключ_пропускает_дальше() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "ключ-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean passed = new AtomicBoolean();

        filter.doFilter(request, response, (req, res) -> passed.set(true));

        assertThat(passed).isTrue();
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void без_заголовка_401_и_цепочка_не_идёт() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean passed = new AtomicBoolean();

        filter.doFilter(request, response, (req, res) -> passed.set(true));

        assertThat(passed).isFalse();
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).isEqualTo("text/plain;charset=UTF-8");
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
    }

    @Test
    void неизвестный_ключ_401_и_цепочка_не_идёт() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "чужой");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean passed = new AtomicBoolean();

        filter.doFilter(request, response, (req, res) -> passed.set(true));

        assertThat(passed).isFalse();
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
    }
}
