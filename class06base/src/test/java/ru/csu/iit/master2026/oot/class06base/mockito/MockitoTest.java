package ru.csu.iit.master2026.oot.class06base.mockito;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.csu.iit.master2026.oot.class06base.doubles.AuditLog;
import ru.csu.iit.master2026.oot.class06base.doubles.Mailer;
import ru.csu.iit.master2026.oot.class06base.doubles.PasswordReset;
import ru.csu.iit.master2026.oot.class06base.doubles.TokenStore;
import ru.csu.iit.master2026.oot.class06base.doubles.User;
import ru.csu.iit.master2026.oot.class06base.doubles.Users;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/** Те же двойники, что в пакете doubles, — без единого самописного класса. */
@ExtendWith(MockitoExtension.class)
class MockitoTest {

    private final User anna = new User("u-1", "anna@example.ru");

    @Mock
    Users users;
    @Mock
    TokenStore tokens;
    @Mock
    Mailer mailer;
    @Mock
    AuditLog audit;

    @Test
    void заглушка_when_thenReturn_мок_verify() {
        when(users.findByEmail("anna@example.ru")).thenReturn(Optional.of(anna));
        when(tokens.issue("u-1")).thenReturn("t1");

        new PasswordReset(users, tokens, mailer, audit).requestReset("anna@example.ru");

        verify(mailer).send("anna@example.ru", "Сброс пароля", "https://shop.example/reset?token=t1");
        verifyNoInteractions(audit);
    }

    @Test
    void ненастроенный_вызов_возвращает_пустое_значение() {
        // findByEmail не настроен: Mockito вернёт Optional.empty(), для int — 0, для List — пустой список
        new PasswordReset(users, tokens, mailer, audit).requestReset("anna@example.ru");

        verifyNoInteractions(tokens, mailer);
    }

    @Test
    void перехватчик_аргументов_достаёт_то_что_передали() {
        when(users.findByEmail(anyString())).thenReturn(Optional.of(anna));
        when(tokens.issue("u-1")).thenReturn("t1");
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);

        new PasswordReset(users, tokens, mailer, audit).requestReset("anna@example.ru");

        verify(mailer).send(eq("anna@example.ru"), eq("Сброс пароля"), body.capture());
        assertThat(body.getValue()).endsWith("token=t1");
    }

    @Test
    void final_класс_тоже_мокается() {
        // PasswordReset — final. Прокси JDK так не умеет, подкласс тоже: Mockito 5 переписывает байт-код класса
        PasswordReset reset = mock(PasswordReset.class);
        when(reset.confirm("t1", "n3w-pa55")).thenReturn(true);

        assertThat(reset.confirm("t1", "n3w-pa55")).isTrue();
        assertThat(reset.confirm("t2", "n3w-pa55")).isFalse();
    }

    @Test
    void хрупкий_тест_фиксирует_каждый_вызов_и_их_порядок() {
        when(users.findByEmail("anna@example.ru")).thenReturn(Optional.of(anna));
        when(tokens.issue("u-1")).thenReturn("t1");

        new PasswordReset(users, tokens, mailer, audit).requestReset("anna@example.ru");

        // Проверяется устройство метода. Добавь в requestReset кеш пользователей или второй
        // запрос в базу — тест упадёт, хотя письмо клиенту то же самое
        InOrder order = inOrder(users, tokens, mailer);
        order.verify(users).findByEmail("anna@example.ru");
        order.verify(tokens).issue("u-1");
        order.verify(mailer).send(eq("anna@example.ru"), eq("Сброс пароля"), startsWith("https://"));
        verifyNoMoreInteractions(users, tokens, mailer, audit);
    }
}
