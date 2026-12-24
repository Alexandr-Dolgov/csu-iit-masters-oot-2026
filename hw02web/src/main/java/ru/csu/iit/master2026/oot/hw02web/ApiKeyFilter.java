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

/** Фильтр API-ключа: без ключа или с неизвестным — 401. */
public final class ApiKeyFilter implements Filter {

    private final Set<String> keys;

    public ApiKeyFilter(Set<String> keys) {
        this.keys = keys;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpReq = (HttpServletRequest) request;
        HttpServletResponse httpResp = (HttpServletResponse) response;

        String apiKey = httpReq.getHeader("X-Api-Key");
        if (apiKey == null || !keys.contains(apiKey)) {
            httpResp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            httpResp.setContentType("text/plain;charset=UTF-8");
            httpResp.getWriter().write("Нужен ключ API");
            return;
        }

        chain.doFilter(request, response);
    }
}