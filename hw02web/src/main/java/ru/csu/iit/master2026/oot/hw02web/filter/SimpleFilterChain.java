package ru.csu.iit.master2026.oot.hw02web.filter;

import jakarta.servlet.*;

import java.io.IOException;
import java.util.List;

public class SimpleFilterChain implements FilterChain {

    private final List<Filter> filters;
    private final Servlet servlet;

    private int currentIndex = 0;
    private boolean completed = false;

    public SimpleFilterChain(List<Filter> filters, Servlet servlet) {
        this.filters = List.copyOf(filters);
        this.servlet = servlet;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response) throws IOException, ServletException {

        if (completed) {
            throw new IllegalStateException("Цепочка уже завершена");
        }

        if (currentIndex < filters.size()) {
            Filter currentFilter = filters.get(currentIndex);
            currentIndex++;
            currentFilter.doFilter(request, response, this);
        }
        else {
            completed = true;
            servlet.service(request, response);
        }
    }
}
