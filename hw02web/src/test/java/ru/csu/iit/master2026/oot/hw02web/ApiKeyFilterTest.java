package ru.csu.iit.master2026.oot.hw02web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ApiKeyFilterTest {

    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final ApiKeyFilter filter = new ApiKeyFilter(Set.of("key-1", "key-2"));
    private final MockFilterChain chain = new MockFilterChain();

    @Test
    void известный_ключ_пропускает_запрос() throws Exception {
        request.addHeader("X-Api-Key", "key-2");

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isSameAs(request);
    }

    @Test
    void отсутствующий_ключ_отклоняется() throws Exception {
        assertRejected();
    }

    @Test
    void неизвестный_ключ_отклоняется() throws Exception {
        request.addHeader("X-Api-Key", "unknown");
        assertRejected();
    }

    private void assertRejected() throws Exception {
        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
        assertThat(chain.getRequest()).isNull();
    }
}
