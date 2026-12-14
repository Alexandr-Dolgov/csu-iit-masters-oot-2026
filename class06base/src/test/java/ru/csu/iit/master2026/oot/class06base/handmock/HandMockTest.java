package ru.csu.iit.master2026.oot.class06base.handmock;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import ru.csu.iit.master2026.oot.class06base.doubles.AuditLog;
import ru.csu.iit.master2026.oot.class06base.doubles.Mailer;
import ru.csu.iit.master2026.oot.class06base.doubles.PasswordReset;
import ru.csu.iit.master2026.oot.class06base.doubles.TokenStore;
import ru.csu.iit.master2026.oot.class06base.doubles.User;
import ru.csu.iit.master2026.oot.class06base.doubles.Users;

import java.lang.reflect.Proxy;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.class06base.handmock.HandMock.calls;
import static ru.csu.iit.master2026.oot.class06base.handmock.HandMock.mock;
import static ru.csu.iit.master2026.oot.class06base.handmock.HandMock.when;

class HandMockTest {

    @Test
    void самодельный_мок_отвечает_заготовкой_и_запоминает_вызовы() {
        Users users = mock(Users.class);
        TokenStore tokens = mock(TokenStore.class);
        Mailer mailer = mock(Mailer.class);
        when(users.findByEmail("anna@example.ru"))
                .thenReturn(Optional.of(new User("u-1", "anna@example.ru")));
        when(tokens.issue("u-1")).thenReturn("t1");

        new PasswordReset(users, tokens, mailer, mock(AuditLog.class)).requestReset("anna@example.ru");

        assertThat(calls(users)).containsExactly("findByEmail(anna@example.ru)");
        assertThat(calls(mailer)).containsExactly(
                "send(anna@example.ru, Сброс пароля, https://shop.example/reset?token=t1)");
    }

    @Test
    void ненастроенный_вызов_возвращает_пустое_значение() {
        Users users = mock(Users.class);

        assertThat(users.findByEmail("boris@example.ru")).isEmpty();
    }

    @Test
    void мок_это_прокси_jdk() {
        Users users = mock(Users.class);

        assertThat(Proxy.isProxyClass(users.getClass())).isTrue();
        assertThat(users.getClass().getName()).startsWith("jdk.proxy");
    }

    @Test
    void класс_прокси_jdk_не_замокать() {
        assertThatThrownBy(() -> mock(PasswordReset.class))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("is not an interface");
    }

    @Test
    void mockito_мокает_класс_без_прокси_jdk() {
        // Mockito генерирует байт-код библиотекой ByteBuddy. Инлайн-мок не создаёт нового класса:
        // агент переписывает методы PasswordReset, и они спрашивают Mockito, мок ли this
        PasswordReset reset = Mockito.mock(PasswordReset.class);

        assertThat(Proxy.isProxyClass(reset.getClass())).isFalse();
        assertThat(reset.getClass()).isEqualTo(PasswordReset.class);
        assertThat(Mockito.mockingDetails(reset).isMock()).isTrue();
    }
}
