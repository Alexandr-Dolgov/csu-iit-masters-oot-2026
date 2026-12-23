package ru.csu.iit.master2026.oot.hw02di;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MiniContextExampleTest {

    /** Склад и витрина: витрине нужен склад. */
    record Stock(int items) {}

    record Shop(Stock stock) {}

    static class ShopConfig {

        @Bean
        Stock stock() {
            return new Stock(5);
        }

        @Bean
        Shop shop(Stock stock) {
            return new Shop(stock);
        }
    }

    @Test
    void витрина_получает_тот_же_склад() {
        MiniContext context = new MiniContext(ShopConfig.class);

        assertThat(context.getBean(Shop.class).stock()).isSameAs(context.getBean(Stock.class));
    }

    interface Greeter {
        String greet();
    }

    static class GreeterImpl implements Greeter {
        @Override
        public String greet() {
            return "hi";
        }
    }

    static class ProxyConfig {
        @Bean
        Greeter greeter() {
            return new GreeterImpl();
        }

        @Bean
        BeanPostProcessor proxyBpp() {
            return (bean, name) -> {
                if (bean instanceof Greeter target) {
                    return Proxy.newProxyInstance(
                            Greeter.class.getClassLoader(),
                            new Class<?>[]{Greeter.class},
                            (proxy, method, args) -> method.invoke(target, args)
                    );
                }
                return bean;
            };
        }
    }

    @Test
    void постпроцессор_оборачивает_в_прокси_и_находится_по_интерфейсу() {
        MiniContext context = new MiniContext(ProxyConfig.class);

        Greeter greeter = context.getBean(Greeter.class);
        assertThat(Proxy.isProxyClass(greeter.getClass())).isTrue();
        assertThat(greeter.greet()).isEqualTo("hi");
        assertThatThrownBy(() -> context.getBean(GreeterImpl.class))
                .isInstanceOf(IllegalStateException.class);
    }

    static class PrototypeConfig {
        private final AtomicInteger seq = new AtomicInteger();

        @Bean
        @Prototype
        String token() {
            return "tok-" + seq.incrementAndGet();
        }
    }

    @Test
    void prototype_создаёт_новый_объект_на_каждый_getBean() {
        MiniContext context = new MiniContext(PrototypeConfig.class);

        assertThat(context.getBean(String.class)).isNotEqualTo(context.getBean(String.class));
    }

    record A(B b) {}

    record B(A a) {}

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
    void цикл_зависимостей_бросает_IllegalStateException_с_путём() {
        assertThatThrownBy(() -> new MiniContext(CycleConfig.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("b -> a -> b");
    }

    static class DuplicateConfig {
        @Bean
        String first() {
            return "1";
        }

        @Bean
        String second() {
            return "2";
        }
    }

    @Test
    void отсутствие_и_дубликат_бина_дают_понятные_ошибки() {
        MiniContext empty = new MiniContext();
        assertThatThrownBy(() -> empty.getBean(String.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Нет бина типа java.lang.String");

        MiniContext dup = new MiniContext(DuplicateConfig.class);
        assertThatThrownBy(() -> dup.getBean(String.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("first")
                .hasMessageContaining("second");
    }
}
