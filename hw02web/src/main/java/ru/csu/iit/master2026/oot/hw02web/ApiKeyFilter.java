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

/** Проверка ключа API: нет заголовка или ключ неизвестен — 401, цепочка дальше не идёт. */
public final class ApiKeyFilter implements Filter {

    private final Set<String> keys;

    public ApiKeyFilter(Set<String> keys) {
        this.keys = Set.copyOf(keys);
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String key = request.getHeader("X-Api-Key");
        if (key == null || !keys.contains(key)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write("Нужен ключ API");
            return;
        }
        chain.doFilter(req, res);
    }
}