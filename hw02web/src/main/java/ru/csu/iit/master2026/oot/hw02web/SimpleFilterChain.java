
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

    private int nextFilterIndex = 0;
    private boolean servletInvoked = false;

    public SimpleFilterChain(List<Filter> filters, Servlet servlet) {
        this.filters = List.copyOf(
                Objects.requireNonNull(filters, "filters не должен быть null")
        );
        this.servlet = Objects.requireNonNull(
                servlet, "servlet не должен быть null"
        );
    }

    @Override
    public void doFilter(
            ServletRequest request,
            ServletResponse response
    ) throws IOException, ServletException {

        if (servletInvoked) {
            throw new IllegalStateException(
                    "Цепочка уже довела запрос до сервлета"
            );
        }

        if (nextFilterIndex < filters.size()) {
            Filter nextFilter = filters.get(nextFilterIndex);
            nextFilterIndex++;

            nextFilter.doFilter(request, response, this);
            return;
        }

        servletInvoked = true;
        servlet.service(request, response);
    }
}
