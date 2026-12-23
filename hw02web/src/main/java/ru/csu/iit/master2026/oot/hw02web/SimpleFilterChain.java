package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.*;

import java.io.IOException;
import java.util.List;

public final class SimpleFilterChain implements FilterChain {

    private final List<Filter> filters;
    private final Servlet servlet;
    private int index;

    public SimpleFilterChain(List<Filter> filters, Servlet servlet) {
        this.filters = List.copyOf(filters);
        this.servlet = servlet;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response) throws IOException, ServletException {
        if (index < filters.size()) {
            filters.get(index++).doFilter(request, response, this);
        } else if (index == filters.size()) {
            index++;
            servlet.service(request, response);
        } else {
            throw new IllegalStateException("Запрос уже передан сервлету");
        }
    }
}
