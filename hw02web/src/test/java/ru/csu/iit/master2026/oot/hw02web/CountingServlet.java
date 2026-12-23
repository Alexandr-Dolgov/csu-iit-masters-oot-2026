package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Сервлет-счётчик для тестов цепочки. */
class CountingServlet extends HttpServlet {

    private final boolean fail;
    int calls;

    CountingServlet() {
        this(false);
    }

    CountingServlet(boolean fail) {
        this.fail = fail;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        calls++;
        if (fail) {
            throw new ServletException("boom");
        }
        response.setStatus(HttpServletResponse.SC_OK);
        response.getWriter().write("ok");
    }
}
