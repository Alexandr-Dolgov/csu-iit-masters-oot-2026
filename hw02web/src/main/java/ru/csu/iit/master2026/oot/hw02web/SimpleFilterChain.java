package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.Servlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import java.io.IOException;
import java.util.List;

/** Цепочка фильтров, как её проводит контейнер: каждый doFilter передаёт следующему, после последнего — сервлет. */
public final class SimpleFilterChain implements FilterChain {

    private final List<Filter> filters;
    private final Servlet servlet;
    private int index = 0;
    private boolean finished = false;

    public SimpleFilterChain(List<Filter> filters, Servlet servlet) {
        this.filters = List.copyOf(filters);
        this.servlet = servlet;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response)
            throws IOException, ServletException {
        if (finished) {
            throw new IllegalStateException("Цепочка уже пройдена");
        }
        if (index < filters.size()) {
            filters.get(index++).doFilter(request, response, this);
        } else {
            finished = true;
            servlet.service(request, response);
        }
    }
}