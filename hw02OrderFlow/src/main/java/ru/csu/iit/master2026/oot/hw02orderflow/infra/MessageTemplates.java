package ru.csu.iit.master2026.oot.hw02orderflow.infra;

/**
 * Абстрактная фабрика текстов уведомлений: фразы и формат денег одного языка.
 * Чтобы фразы и суммы не разъехались.
 */
public interface MessageTemplates {

    Phrases phrases();

    MoneyFormat moneyFormat();
}
