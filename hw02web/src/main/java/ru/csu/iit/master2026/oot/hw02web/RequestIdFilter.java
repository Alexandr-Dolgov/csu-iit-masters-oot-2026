package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.function.Supplier;

/** Фильтр номера запроса: берёт из заголовка или генерирует. */
public final class RequestIdFilter implements Filter {

    private final Supplier<String> ids;

    public RequestIdFilter(Supplier<String> ids) {
        this.ids = ids;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpReq = (HttpServletRequest) request;
        HttpServletResponse httpResp = (HttpServletResponse) response;

        String requestId = httpReq.getHeader("X-Request-Id");
        if (requestId == null) {
            requestId = ids.get();
        }

        request.setAttribute("requestId", requestId);
        httpResp.setHeader("X-Request-Id", requestId);

        chain.doFilter(request, response);
    }
}