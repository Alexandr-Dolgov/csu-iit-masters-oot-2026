package ru.csu.iit.master2026.oot.class06base.doubles;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TestDoublesTest {

    private final User anna = new User("u-1", "anna@example.ru");

    @Test
    void пустышка_заполняет_параметр_и_не_вызывается() {
        SpyMailer mailer = new SpyMailer();
        PasswordReset reset = new PasswordReset(
                new StubUsers(anna), new InMemoryTokenStore(), mailer, new DummyAuditLog());

        reset.requestReset("anna@example.ru");

        assertThat(mailer.sent).hasSize(1);
    }

    @Test
    void заглушка_отвечает_заготовкой_неизвестному_адресу_письма_нет() {
        SpyMailer mailer = new SpyMailer();
        PasswordReset reset = new PasswordReset(
                new StubUsers(null), new InMemoryTokenStore(), mailer, new DummyAuditLog());

        reset.requestReset("anna@example.ru");

        assertThat(mailer.sent).isEmpty();
    }

    @Test
    void шпион_запоминает_тест_проверяет_состояние_после_действия() {
        SpyMailer mailer = new SpyMailer();
        PasswordReset reset = new PasswordReset(
                new StubUsers(anna), new InMemoryTokenStore(), mailer, new DummyAuditLog());

        reset.requestReset("anna@example.ru");

        assertThat(mailer.sent).containsExactly(new SpyMailer.Letter(
                "anna@example.ru", "Сброс пароля", "https://shop.example/reset?token=t1"));
    }

    @Test
    void мок_ожидания_до_действия_проверяет_сам() {
        MockMailer mailer = new MockMailer().expectLetter("anna@example.ru", "Сброс пароля");
        PasswordReset reset = new PasswordReset(
                new StubUsers(anna), new InMemoryTokenStore(), mailer, new DummyAuditLog());

        reset.requestReset("anna@example.ru");

        mailer.verify();
    }

    @Test
    void мок_падает_на_неожиданном_вызове_сразу() {
        MockMailer mailer = new MockMailer();
        PasswordReset reset = new PasswordReset(
                new StubUsers(anna), new InMemoryTokenStore(), mailer, new DummyAuditLog());

        assertThatThrownBy(() -> reset.requestReset("anna@example.ru"))
                .isInstanceOf(AssertionError.class)
                .hasMessage("неожиданное письмо: anna@example.ru / Сброс пароля");
    }

    @Test
    void фейк_работает_по_настоящему_токен_одноразовый() {
        SpyMailer mailer = new SpyMailer();
        List<String> audit = new ArrayList<>();
        PasswordReset reset = new PasswordReset(
                new StubUsers(anna), new InMemoryTokenStore(), mailer, audit::add);
        reset.requestReset("anna@example.ru");
        String link = mailer.sent.getFirst().body();
        String token = link.substring(link.indexOf("token=") + "token=".length());

        assertThat(reset.confirm(token, "n3w-pa55")).isTrue();
        assertThat(reset.confirm(token, "n3w-pa55")).isFalse();
        assertThat(audit).containsExactly("пароль изменён: u-1");
    }

    @Test
    void двойник_узкого_интерфейса_одна_лямбда() {
        List<String> letters = new ArrayList<>();
        PasswordReset reset = new PasswordReset(
                new StubUsers(anna), new InMemoryTokenStore(),
                (to, subject, body) -> letters.add(to), new DummyAuditLog());

        reset.requestReset("anna@example.ru");

        assertThat(letters).containsExactly("anna@example.ru");
    }
}
