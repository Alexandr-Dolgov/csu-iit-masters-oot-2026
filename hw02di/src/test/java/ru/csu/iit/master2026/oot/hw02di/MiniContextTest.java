package ru.csu.iit.master2026.oot.hw02di;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MiniContextTest {

    record NumberBox(int value) {
    }

    record Holder(NumberBox box) {
    }

    static class SingletonConfig {
        @Bean
        NumberBox numberBox() {
            return new NumberBox(10);
        }

        @Bean
        Holder holder(NumberBox box) {
            return new Holder(box);
        }
    }

    @Test
    void singleton_создаётся_один_раз_и_внедряется_как_та_же_ссылка() {
        MiniContext context = new MiniContext(SingletonConfig.class);

        assertThat(context.getBean(NumberBox.class))
                .isSameAs(context.getBean(NumberBox.class));
        assertThat(context.getBean(Holder.class).box())
                .isSameAs(context.getBean(NumberBox.class));
    }

    record Token(int number) {
    }

    record TokenHolder(Token token) {
    }

    static class PrototypeConfig {
        private final AtomicInteger sequence = new AtomicInteger();

        @Bean
        @Prototype
        Token token() {
            return new Token(sequence.incrementAndGet());
        }

        @Bean
        TokenHolder tokenHolder(Token token) {
            return new TokenHolder(token);
        }
    }

    @Test
    void prototype_создаётся_при_каждом_получении_и_внедрении() {
        MiniContext context = new MiniContext(PrototypeConfig.class);

        Token first = context.getBean(Token.class);
        Token second = context.getBean(Token.class);

        assertThat(first).isNotSameAs(second);
        assertThat(first.number()).isNotEqualTo(second.number());

        TokenHolder holder = context.getBean(TokenHolder.class);
        assertThat(holder.token()).isNotSameAs(first);
        assertThat(holder.token()).isNotSameAs(second);

        // Сам holder — singleton, поэтому внутри него остаётся один внедрённый Token.
        assertThat(context.getBean(TokenHolder.class)).isSameAs(holder);
        assertThat(context.getBean(TokenHolder.class).token()).isSameAs(holder.token());
    }

    static class MissingConfig {
        @Bean
        NumberBox numberBox() {
            return new NumberBox(1);
        }
    }

    @Test
    void отсутствие_бина_даёт_понятную_ошибку() {
        MiniContext context = new MiniContext(MissingConfig.class);

        assertThatThrownBy(() -> context.getBean(String.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет бина типа String");
    }

    static class AmbiguousConfig {
        @Bean
        String first() {
            return "first";
        }

        @Bean
        String second() {
            return "second";
        }
    }

    @Test
    void несколько_бинов_одного_типа_дают_ошибку_с_именами() {
        MiniContext context = new MiniContext(AmbiguousConfig.class);

        assertThatThrownBy(() -> context.getBean(String.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("first")
                .hasMessageContaining("second");
    }

    record A(B b) {
    }

    record B(A a) {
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

    @Test
    void циклическая_зависимость_показывает_путь() {
        assertThatThrownBy(() -> new MiniContext(CycleConfig.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("a → b → a");
    }

    interface Greeting {
        String say();
    }

    static class GreetingService implements Greeting {
        @Override
        public String say() {
            return "Привет";
        }
    }

    static class ProxyConfig {
        @Bean
        BeanPostProcessor proxyProcessor() {
            return (bean, name) -> {
                if (bean instanceof GreetingService) {
                    return Proxy.newProxyInstance(
                            Greeting.class.getClassLoader(),
                            new Class<?>[]{Greeting.class},
                            (proxy, method, args) -> method.invoke(bean, args)
                    );
                }
                return bean;
            };
        }

        @Bean
        GreetingService greetingService() {
            return new GreetingService();
        }
    }

    @Test
    void постпроцессор_заменяет_бин_прокси_и_он_доступен_по_интерфейсу() {
        MiniContext context = new MiniContext(ProxyConfig.class);

        Greeting greeting = context.getBean(Greeting.class);

        assertThat(greeting.say()).isEqualTo("Привет");
        assertThat(Proxy.isProxyClass(greeting.getClass())).isTrue();

        assertThatThrownBy(() -> context.getBean(GreetingService.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Нет бина типа GreetingService");
    }
}