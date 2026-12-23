package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Номер запроса: из заголовка {@code X-Request-Id} или от поставщика.
 * Кладёт номер в атрибут запроса {@code requestId} и в заголовок ответа {@code X-Request-Id}.
 */
public final class RequestIdFilter implements Filter {

    private static final String HEADER = "X-Request-Id";
    private static final String ATTRIBUTE = "requestId";

    private final Supplier<String> ids;

    public RequestIdFilter(Supplier<String> ids) {
        this.ids = Objects.requireNonNull(ids);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String id = req.getHeader(HEADER);
        if (id == null) {
            id = ids.get();
        }

        req.setAttribute(ATTRIBUTE, id);
        res.setHeader(HEADER, id);
        chain.doFilter(request, response);
    }
}
