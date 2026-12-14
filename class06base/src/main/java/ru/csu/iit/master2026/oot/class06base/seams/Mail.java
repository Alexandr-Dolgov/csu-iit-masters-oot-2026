package ru.csu.iit.master2026.oot.class06base.seams;

/** Выделенный интерфейс (Extract Interface): всё, что BillingJob нужно от почты. */
public interface Mail {

    void send(String to, String text);
}
