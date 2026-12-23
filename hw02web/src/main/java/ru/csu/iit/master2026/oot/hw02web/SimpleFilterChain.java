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

/**
 * Как контейнер сервлетов проводит запрос: фильтры по очереди, после последнего — сервлет.
 * Одна цепочка обслуживает один запрос: повторный вызов после сервлета — {@link IllegalStateException}.
 */
public final class SimpleFilterChain implements FilterChain {

    private final List<Filter> filters;
    private final Servlet servlet;
    private int position;
    private boolean reachedServlet;

    public SimpleFilterChain(List<Filter> filters, Servlet servlet) {
        this.filters = List.copyOf(filters);
        this.servlet = Objects.requireNonNull(servlet);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response) throws IOException, ServletException {
        if (reachedServlet) {
            throw new IllegalStateException("Цепочка уже довела запрос до сервлета");
        }

        if (position < filters.size()) {
            Filter next = filters.get(position);
            position++;
            next.doFilter(request, response, this);
        } else {
            reachedServlet = true;
            servlet.service(request, response);
        }
    }
}
