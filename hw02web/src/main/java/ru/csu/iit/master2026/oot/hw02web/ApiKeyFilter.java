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

/** Проверка API-ключа: нет заголовка или ключ неизвестен — 401, дальше не идём. */
public class ApiKeyFilter implements Filter {

    public static final String HEADER = "X-Api-Key";

    private final Set<String> keys;

    public ApiKeyFilter(Set<String> keys) {
        this.keys = Set.copyOf(keys);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String key = httpRequest.getHeader(HEADER);
        if (key == null || !keys.contains(key)) {
            httpResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            httpResponse.setContentType("text/plain;charset=UTF-8");
            httpResponse.getWriter().write("Нужен ключ API");
            return;
        }
        chain.doFilter(request, response);
    }
}