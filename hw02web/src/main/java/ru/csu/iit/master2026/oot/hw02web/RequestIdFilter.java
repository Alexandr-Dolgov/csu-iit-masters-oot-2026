package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.function.Supplier;

public final class RequestIdFilter extends HttpFilter {

    private final Supplier<String> ids;

    public RequestIdFilter(Supplier<String> ids) {
        this.ids = ids;
    }

    @Override
    public void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String id = request.getHeader("X-Request-Id");
        if (id == null) {
            id = ids.get();
        }
        request.setAttribute("requestId", id);
        response.setHeader("X-Request-Id", id);
        chain.doFilter(request, response);
    }
}
