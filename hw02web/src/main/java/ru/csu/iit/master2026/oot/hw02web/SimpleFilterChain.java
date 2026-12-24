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
 * Простая реализация {@link FilterChain}: проводит запрос через список фильтров и в конце
 * вызывает сервлет. Одна цепочка — один запрос: повторный вызов после сервлета запрещён.
 */
public final class SimpleFilterChain implements FilterChain {

    private final List<Filter> filters;
    private final Servlet servlet;
    private int index = 0;
    private boolean completed = false;

    public SimpleFilterChain(List<Filter> filters, Servlet servlet) {
        this.filters = List.copyOf(Objects.requireNonNull(filters, "filters must not be null"));
        this.servlet = Objects.requireNonNull(servlet, "servlet must not be null");
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response)
            throws IOException, ServletException {
        if (completed) {
            throw new IllegalStateException("Цепочка фильтров уже завершена");
        }
        if (index < filters.size()) {
            Filter next = filters.get(index++);
            next.doFilter(request, response, this);
        } else {
            completed = true;
            servlet.service(request, response);
        }
    }
}
