package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Set;

/** Пропускает только запросы с известным ключом. Остальным отвечает сам: 401, цепочка обрывается. */
public final class ApiKeyFilter implements Filter {

    static final String HEADER = "X-Api-Key";

    private final Set<String> keys;

    public ApiKeyFilter(Set<String> keys) {
        this.keys = Set.copyOf(keys);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String key = ((HttpServletRequest) request).getHeader(HEADER);
        if (key == null || !keys.contains(key)) {
            HttpServletResponse http = (HttpServletResponse) response;
            http.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            http.setContentType("text/plain;charset=UTF-8");
            http.getWriter().write("Нужен ключ API");
            return;
        }
        chain.doFilter(request, response);
    }
}
