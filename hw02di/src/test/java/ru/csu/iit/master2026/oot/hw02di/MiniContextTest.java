package ru.csu.iit.master2026.oot.hw02di;

import org.junit.jupiter.api.Test;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MiniContextTest {

    record A(Object dependency) {
    }

    record B(Object dependency) {
    }

    record C(Object dependency) {
    }

    // --- области видимости

    static class Counter {
    }

    record First(Counter counter) {
    }

    record Second(Counter counter) {
    }

    static class SingletonConfig {
        static int created;

        @Bean
        Counter counter() {
            created++;
            return new Counter();
        }

        @Bean
        First first(Counter counter) {
            return new First(counter);
        }

        @Bean
        Second second(Counter counter) {
            return new Second(counter);
        }
    }

    static class PrototypeConfig {
        @Bean
        @Prototype
        Counter counter() {
            return new Counter();
        }

        @Bean
        First first(Counter counter) {
            return new First(counter);
        }

        @Bean
        Second second(Counter counter) {
            return new Second(counter);
        }
    }

    @Test
    void одиночка_создан_один_раз_и_уже_в_конструкторе() {
        SingletonConfig.created = 0;

        MiniContext context = new MiniContext(SingletonConfig.class);

        assertThat(SingletonConfig.created).isEqualTo(1);
        assertThat(context.getBean(First.class).counter()).isSameAs(context.getBean(Second.class).counter());
        assertThat(SingletonConfig.created).isEqualTo(1);
    }

    @Test
    void prototype_новый_на_каждый_getBean_и_внедрение() {
        MiniContext context = new MiniContext(PrototypeConfig.class);

        assertThat(context.getBean(Counter.class)).isNotSameAs(context.getBean(Counter.class));
        assertThat(context.getBean(First.class).counter()).isNotSameAs(context.getBean(Second.class).counter());
        assertThat(context.getBean(First.class)).isSameAs(context.getBean(First.class));
    }

    // --- поиск по типу

    static class StockConfig {
        @Bean
        Integer stock() {
            return 5;
        }
    }

    static class ShopConfig {
        @Bean
        A shop(Integer stock) {
            return new A(stock);
        }
    }

    static class TwoNumbers {
        @Bean
        Integer whole() {
            return 1;
        }

        @Bean
        Long big() {
            return 2L;
        }
    }

    @Test
    void зависимость_из_другой_конфигурации_порядок_не_важен() {
        assertThat(new MiniContext(ShopConfig.class, StockConfig.class).getBean(A.class)).isEqualTo(new A(5));
    }

    @Test
    void находит_по_базовому_типу() {
        assertThat(new MiniContext(StockConfig.class).getBean(Number.class)).isEqualTo(5);
    }

    @Test
    void бина_нет() {
        assertThatThrownBy(() -> new MiniContext(StockConfig.class).getBean(String.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет бина типа String");
        assertThatThrownBy(() -> new MiniContext(ShopConfig.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет бина типа Integer");
    }

    @Test
    void кандидатов_несколько_названы_все() {
        assertThatThrownBy(() -> new MiniContext(TwoNumbers.class).getBean(Number.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("whole")
                .hasMessageContaining("big");
    }

    // --- циклы

    static class Cycle {
        @Bean
        A a(B b) {
            return new A(b);
        }

        @Bean
        B b(A a) {
            return new B(a);
        }
    }

    static class PrototypeCycleBehindEntry {
        @Bean
        @Prototype
        A aEntry(B b) {
            return new A(b);
        }

        @Bean
        @Prototype
        B b(C c) {
            return new B(c);
        }

        @Bean
        @Prototype
        C c(B b) {
            return new C(b);
        }
    }

    @Test
    void цикл_назван_по_именам_бинов() {
        assertThatThrownBy(() -> new MiniContext(Cycle.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("a → b → a");
    }

    @Test
    void цикл_из_prototype_найден_в_конструкторе_в_пути_только_сам_цикл() {
        assertThatThrownBy(() -> new MiniContext(PrototypeCycleBehindEntry.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Цикл зависимостей: b → c → b");
    }

    // --- постпроцессоры

    @Retention(RetentionPolicy.RUNTIME)
    @interface Logged {
    }

    interface Prices {
        int price(String sku);
    }

    @Logged
    static class WarehousePrices implements Prices {
        @Override
        public int price(String sku) {
            return 2490;
        }
    }

    static class LoggingPostProcessor implements BeanPostProcessor {
        final List<String> log = new ArrayList<>();
        final List<String> seen = new ArrayList<>();

        @Override
        public Object afterInit(Object bean, String name) {
            seen.add(name);
            if (!bean.getClass().isAnnotationPresent(Logged.class)) {
                return bean;
            }
            return Proxy.newProxyInstance(bean.getClass().getClassLoader(), bean.getClass().getInterfaces(),
                    (self, method, args) -> {
                        log.add(name + "." + method.getName());
                        try {
                            return method.invoke(bean, args);
                        } catch (InvocationTargetException e) {
                            throw e.getCause();
                        }
                    });
        }
    }

    static class LoggedConfig {
        @Bean
        WarehousePrices aPrices() {
            return new WarehousePrices();
        }

        @Bean
        A shop(Prices prices) {
            return new A(prices);
        }

        /** По имени — последний, но создан будет первым. */
        @Bean
        LoggingPostProcessor zLogging() {
            return new LoggingPostProcessor();
        }
    }

    @Test
    void постпроцессор_создан_первым_и_подменил_бин_прокси() {
        MiniContext context = new MiniContext(LoggedConfig.class);
        LoggingPostProcessor logging = context.getBean(LoggingPostProcessor.class);

        assertThat(context.getBean(Prices.class).price("Чайник")).isEqualTo(2490);

        assertThat(logging.log).containsExactly("aPrices.price");
        assertThat(logging.seen).containsExactly("aPrices", "shop");
        assertThat(context.getBean(A.class).dependency()).isSameAs(context.getBean(Prices.class));
    }

    @Test
    void после_прокси_бин_есть_по_интерфейсу_но_не_по_классу() {
        MiniContext context = new MiniContext(LoggedConfig.class);

        assertThat(context.getBean(Prices.class)).isNotInstanceOf(WarehousePrices.class);
        assertThatThrownBy(() -> context.getBean(WarehousePrices.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет бина типа WarehousePrices");
    }

    static class BrokenConfig {
        @Bean
        A broken() {
            throw new IllegalArgumentException("нет файла настроек");
        }
    }

    @Test
    void сбой_в_методе_бина_назван_бин_и_причина() {
        assertThatThrownBy(() -> new MiniContext(BrokenConfig.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("broken")
                .hasRootCauseMessage("нет файла настроек");
    }
}
