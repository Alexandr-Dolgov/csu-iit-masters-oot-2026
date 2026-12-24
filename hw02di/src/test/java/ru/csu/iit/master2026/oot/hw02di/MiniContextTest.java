package ru.csu.iit.master2026.oot.hw02di;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MiniContextTest {

    interface Greeter {
        String greet();
    }

    record HelloGreeter() implements Greeter {
        @Override
        public String greet() {
            return "hello";
        }
    }

    record Ticket(int number) {
    }

    static class BasicConfig {

        @Bean
        Greeter greeter() {
            return new HelloGreeter();
        }
    }

    static class TwoGreetersConfig {

        @Bean
        Greeter first() {
            return new HelloGreeter();
        }

        @Bean
        Greeter second() {
            return () -> "other";
        }
    }

    static class PrototypeConfig {

        @Bean
        @Prototype
        Ticket ticket() {
            return new Ticket(1);
        }

        @Bean
        List<Ticket> tickets(Ticket first, Ticket second) {
            return List.of(first, second);
        }
    }

    static class CycleConfig {

        @Bean
        A a(B b) {
            return new A(b);
        }

        @Bean
        B b(A a) {
            return new B(a);
        }
    }

    record A(B b) {
    }

    record B(A a) {
    }

    static class ProxyConfig {

        @Bean
        BeanPostProcessor logging() {
            return (bean, name) -> {
                if (!(bean instanceof Greeter greeter)) {
                    return bean;
                }
                return Proxy.newProxyInstance(
                        Greeter.class.getClassLoader(),
                        new Class<?>[]{Greeter.class},
                        (self, method, args) -> method.invoke(greeter, args));
            };
        }

        @Bean
        HelloGreeter greeter() {
            return new HelloGreeter();
        }
    }

    @Test
    void бин_находится_по_интерфейсу() {
        MiniContext context = new MiniContext(BasicConfig.class);

        assertThat(context.getBean(Greeter.class).greet()).isEqualTo("hello");
        assertThat(context.getBean(HelloGreeter.class).greet()).isEqualTo("hello");
    }

    @Test
    void нет_бина_понятная_ошибка() {
        MiniContext context = new MiniContext(BasicConfig.class);

        assertThatThrownBy(() -> context.getBean(Ticket.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет бина типа " + Ticket.class.getName());
    }

    @Test
    void два_бина_одного_типа_ошибка_с_именами() {
        MiniContext context = new MiniContext(TwoGreetersConfig.class);

        assertThatThrownBy(() -> context.getBean(Greeter.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("first")
                .hasMessageContaining("second");
    }

    @Test
    void prototype_новый_на_каждый_getBean_и_на_каждое_внедрение() {
        MiniContext context = new MiniContext(PrototypeConfig.class);

        Ticket one = context.getBean(Ticket.class);
        Ticket two = context.getBean(Ticket.class);
        List<Ticket> injected = context.getBean(List.class);

        assertThat(one).isNotSameAs(two);
        assertThat(injected.get(0)).isNotSameAs(injected.get(1));
        assertThat(injected.get(0)).isNotSameAs(one);
    }

    @Test
    void цикл_показывает_путь_из_имён() {
        assertThatThrownBy(() -> new MiniContext(CycleConfig.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("a → b → a");
    }

    @Test
    void постпроцессор_подменяет_бин_прокси_находится_по_интерфейсу() {
        MiniContext context = new MiniContext(ProxyConfig.class);

        Greeter greeter = context.getBean(Greeter.class);

        assertThat(Proxy.isProxyClass(greeter.getClass())).isTrue();
        assertThat(greeter.greet()).isEqualTo("hello");
        assertThatThrownBy(() -> context.getBean(HelloGreeter.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет бина типа " + HelloGreeter.class.getName());
    }

    @Test
    void несколько_конфигураций_собираются_вместе() {
        MiniContext context = new MiniContext(BasicConfig.class, PrototypeConfig.class);

        assertThat(context.getBean(Greeter.class).greet()).isEqualTo("hello");
        assertThat(context.getBean(Ticket.class).number()).isEqualTo(1);
    }
}
