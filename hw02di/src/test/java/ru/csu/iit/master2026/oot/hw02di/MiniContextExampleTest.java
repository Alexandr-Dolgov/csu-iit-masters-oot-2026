package ru.csu.iit.master2026.oot.hw02di;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

//@Disabled("Снимите отметку, когда MiniContext будет готов")
class MiniContextExampleTest {

    record Stock(int items) {}

    record Shop(Stock stock) {}

    record TwoStocks(Stock first, Stock second) {}


    // Конфигурация магазина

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


    // Конфигурация Prototype

    static class PrototypeConfig {

        @Bean
        @Prototype
        Stock temporaryStock() {
            return new Stock(10);
        }
    }


    // Конфигурация двух внедряемых Prototype-бинов

    static class PrototypeInjectionConfig {

        @Bean
        @Prototype
        Stock stock() {
            return new Stock(10);
        }

        @Bean
        TwoStocks twoStocks(Stock first, Stock second) {
            return new TwoStocks(first, second);
        }
    }


    // Конфигурация BeanPostProcessor

    static class ProcessorConfig {

        static List<String> processed = new ArrayList<>();

        @Bean
        BeanPostProcessor processor() {
            return (bean, name) -> {
                processed.add(name);
                return bean;
            };
        }

        @Bean
        @Prototype
        Stock stock() {
            return new Stock(5);
        }
    }


    // Конфигурация циклической зависимости

    static class CircularConfig {

        record A(B b) {}

        record B(A a) {}

        @Bean
        A a(B b) {
            return new A(b);
        }

        @Bean
        B b(A a) {
            return new B(a);
        }
    }


    // Конфигурация нескольких бинов одного типа

    static class MultipleBeansConfig {

        @Bean
        Stock firstStock() {
            return new Stock(5);
        }

        @Bean
        Stock secondStock() {
            return new Stock(10);
        }
    }


    @Test
    void витрина_получает_тот_же_склад() {

        MiniContext context = new MiniContext(ShopConfig.class);

        assertThat(context.getBean(Shop.class).stock())
                .isSameAs(context.getBean(Stock.class));
    }


    @Test
    void prototype_каждый_раз_создаёт_новый_объект() {

        MiniContext context = new MiniContext(PrototypeConfig.class);

        Stock first = context.getBean(Stock.class);
        Stock second = context.getBean(Stock.class);

        assertThat(first).isNotSameAs(second);
    }


    @Test
    void prototype_при_каждом_внедрении_создаёт_новый_объект() {

        MiniContext context =
                new MiniContext(PrototypeInjectionConfig.class);

        TwoStocks twoStocks = context.getBean(TwoStocks.class);

        assertThat(twoStocks.first())
                .isNotSameAs(twoStocks.second());
    }


    @Test
    void postProcessor_обрабатывает_созданные_бины() {

        ProcessorConfig.processed.clear();

        MiniContext context = new MiniContext(ProcessorConfig.class);

        context.getBean(Stock.class);

        assertThat(ProcessorConfig.processed)
                .contains("stock");
    }


    @Test
    void postProcessor_обрабатывает_каждый_prototype() {

        ProcessorConfig.processed.clear();

        MiniContext context = new MiniContext(ProcessorConfig.class);

        context.getBean(Stock.class);
        context.getBean(Stock.class);

        assertThat(ProcessorConfig.processed)
                .containsExactly("stock", "stock");
    }


    @Test
    void циклическая_зависимость_вызывает_ошибку() {

        assertThatThrownBy(() ->
                new MiniContext(CircularConfig.class)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("a")
                .hasMessageContaining("b");
    }


    @Test
    void если_бин_не_найден_выбрасывается_ошибка() {

        MiniContext context = new MiniContext(ShopConfig.class);

        assertThatThrownBy(() ->
                context.getBean(Runnable.class)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет бина типа Runnable");
    }


    @Test
    void если_найдено_несколько_бинов_выбрасывается_ошибка() {

        MiniContext context =
                new MiniContext(MultipleBeansConfig.class);

        assertThatThrownBy(() ->
                context.getBean(Stock.class)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("firstStock")
                .hasMessageContaining("secondStock");
    }
}
