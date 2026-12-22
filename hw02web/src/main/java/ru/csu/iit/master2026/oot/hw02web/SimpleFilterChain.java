package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.Servlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import java.io.IOException;
import java.util.List;

public class SimpleFilterChain implements FilterChain {

    private final List<Filter> filters;
    private final Servlet servlet;

    private int currentFilter = 0;
    private boolean servletInvoked = false;

    public SimpleFilterChain(List<Filter> filters, Servlet servlet) {
        this.filters = List.copyOf(filters);
        this.servlet = servlet;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response)
            throws IOException, ServletException {

        if (currentFilter < filters.size()) {
            Filter filter = filters.get(currentFilter);
            currentFilter++;

            filter.doFilter(request, response, this);
            return;
        }

        if (servletInvoked) {
            throw new IllegalStateException("Цепочка уже вызывала сервлет");
        }

        servletInvoked = true;
        servlet.service(request, response);
    }
}