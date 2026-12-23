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

/** Номер запроса: из заголовка клиента или новый. По нему связывают записи журнала и ответ. */
public final class RequestIdFilter implements Filter {

    static final String HEADER = "X-Request-Id";
    static final String ATTRIBUTE = "requestId";

    private final Supplier<String> ids;

    public RequestIdFilter(Supplier<String> ids) {
        this.ids = ids;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String received = ((HttpServletRequest) request).getHeader(HEADER);
        String id = received != null ? received : ids.get();
        request.setAttribute(ATTRIBUTE, id);
        ((HttpServletResponse) response).setHeader(HEADER, id);
        chain.doFilter(request, response);
    }
}
