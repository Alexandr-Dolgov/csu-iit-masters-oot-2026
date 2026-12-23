package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.Servlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Паттерн «Цепочка обязанностей», как её ведёт контейнер сервлетов: каждый {@code doFilter} — шаг
 * к следующему фильтру, после последнего — к сервлету. Помнит позицию, поэтому живёт один запрос.
 */
public final class SimpleFilterChain implements FilterChain {

    private final List<Filter> filters;
    private final Servlet servlet;
    private int next = 0;

    public SimpleFilterChain(List<Filter> filters, Servlet servlet) {
        this.filters = List.copyOf(filters);
        this.servlet = servlet;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response) throws IOException, ServletException {
        if (next > filters.size()) {
            throw new IllegalStateException("Цепочка уже довела запрос до сервлета: на новый запрос нужна новая");
        }
        // Позиция сдвигается до вызова: фильтр вызовет doFilter этой же цепочки изнутри
        int current = next++;
        if (current < filters.size()) {
            filters.get(current).doFilter(request, response, this);
        } else {
            servlet.service(request, response);
        }
    }
}
