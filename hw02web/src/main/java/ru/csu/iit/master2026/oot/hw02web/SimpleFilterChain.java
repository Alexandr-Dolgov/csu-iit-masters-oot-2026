package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.Servlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

public class SimpleFilterChain implements FilterChain {

    private final List<Filter> filters;
    private final Servlet servlet;
    private int index = 0;
    private boolean isCompleted = false;

    public SimpleFilterChain(List<Filter> filters, Servlet servlet) {
        this.filters = List.copyOf(filters);
        this.servlet = Objects.requireNonNull(servlet);
    }

    @Override
    public void doFilter(
            ServletRequest request,
            ServletResponse response
    ) throws IOException, ServletException {
        if (isCompleted) {
            throw new IllegalStateException("FilterChain уже завершил обработку запроса");
        }

        if (index < filters.size()) {
            Filter next = filters.get(index++);
            next.doFilter(request, response, this);
            return;
        }

        isCompleted = true;
        servlet.service(request, response);
    }
}
