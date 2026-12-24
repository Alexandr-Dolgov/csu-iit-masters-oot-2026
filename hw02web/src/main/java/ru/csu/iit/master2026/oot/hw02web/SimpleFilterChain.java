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

public final class SimpleFilterChain implements FilterChain {

    private final List<Filter> filters;
    private final Servlet servlet;

    private int nextFilterIndex;
    private boolean servletReached;

    public SimpleFilterChain(List<Filter> filters, Servlet servlet) {
        this.filters = List.copyOf(filters);
        this.servlet = Objects.requireNonNull(servlet);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response) throws IOException, ServletException {
        if (servletReached) {
            throw new IllegalStateException("Цепочка уже дошла до сервлета");
        }

        if (nextFilterIndex < filters.size()) {
            Filter nextFilter = filters.get(nextFilterIndex);
            nextFilterIndex++;

            nextFilter.doFilter(request, response, this);
            return;
        }

        servletReached = true;
        servlet.service(request, response);
    }
}