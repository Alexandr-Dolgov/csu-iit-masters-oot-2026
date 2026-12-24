package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.Servlet;

import java.io.IOException;
import java.util.List;

/** Цепочка фильтров: каждый фильтр передаёт запрос следующему, после последнего — сервлету. */
public final class SimpleFilterChain implements FilterChain {

    private final List<Filter> filters;
    private final Servlet servlet;
    private int index = 0;
    private boolean executed = false;

    public SimpleFilterChain(List<Filter> filters, Servlet servlet) {
        this.filters = filters;
        this.servlet = servlet;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response)
            throws IOException, ServletException {
        if (executed) {
            throw new IllegalStateException("Цепочка уже выполнена");
        }

        if (index < filters.size()) {
            Filter filter = filters.get(index);
            index++;
            filter.doFilter(request, response, this);
        } else {
            executed = true;
            servlet.service(request, response);
        }
    }
}