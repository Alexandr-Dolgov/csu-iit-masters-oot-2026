package ru.csu.iit.master2026.oot.hw02di;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MiniContextTest {

    interface Delivery {
    }

    static class Courier implements Delivery {
    }

    static class Pickup implements Delivery {
    }

    record Shop(Delivery delivery) {
    }

    static class DeliveryConfig {
        @Bean
        Courier courier() {
            return new Courier();
        }

        Pickup pickup() {
            return new Pickup();
        }
    }

    static class ShopConfig {
        @Bean
        Shop shop(Delivery delivery) {
            return new Shop(delivery);
        }
    }

    @Test
    void регистрируются_только_методы_с_аннотацией_Bean() {
        MiniContext context = new MiniContext(DeliveryConfig.class);

        assertThat(context.getBean(Courier.class)).isNotNull();
        assertThatThrownBy(() -> context.getBean(Pickup.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет бина типа Pickup");
    }

    @Test
    void зависимость_по_интерфейсу_находится_в_другой_конфигурации() {
        MiniContext context = new MiniContext(ShopConfig.class, DeliveryConfig.class);

        Courier courier = context.getBean(Courier.class);
        assertThat(context.getBean(Delivery.class)).isSameAs(courier);
        assertThat(context.getBean(Shop.class).delivery()).isSameAs(courier);
    }

    static class CountingConfig {
        static int created;

        @Bean
        Courier courier() {
            created++;
            return new Courier();
        }
    }

    @Test
    void singleton_создаётся_один_раз_при_запуске_контекста() {
        CountingConfig.created = 0;
        MiniContext context = new MiniContext(CountingConfig.class);

        assertThat(CountingConfig.created).isOne();
        Courier first = context.getBean(Courier.class);
        assertThat(context.getBean(Courier.class)).isSameAs(first);
        assertThat(CountingConfig.created).isOne();
    }

    record TrackingConfig(List<String> log) {
        TrackingConfig() {
            this(new ArrayList<>());
        }

        @Bean
        Courier courier() {
            return new Courier();
        }

        @Bean
        Shop shop(Courier courier) {
            log.add("Создан магазин");
            return new Shop(courier);
        }
    }

    @Test
    void изменение_состояния_конфигурации_не_создаёт_повторный_singleton() {
        MiniContext context = new MiniContext(TrackingConfig.class);

        assertThat(context.getBean(Shop.class).delivery()).isSameAs(context.getBean(Courier.class));
    }

    static class Basket {
    }

    record Checkout(Basket first, Basket second) {
    }

    static class BasketConfig {
        @Bean
        @Prototype
        Basket basket() {
            return new Basket();
        }

        @Bean
        Checkout checkout(Basket first, Basket second) {
            return new Checkout(first, second);
        }
    }

    @Test
    void каждый_запрос_прототипа_возвращает_новый_объект() {
        MiniContext context = new MiniContext(BasketConfig.class);

        Basket first = context.getBean(Basket.class);
        assertThat(context.getBean(Basket.class)).isNotSameAs(first);
    }

    @Test
    void каждый_параметр_получает_отдельный_экземпляр_прототипа() {
        MiniContext context = new MiniContext(BasketConfig.class);

        Checkout checkout = context.getBean(Checkout.class);
        assertThat(checkout.first()).isNotSameAs(checkout.second());
        assertThat(context.getBean(Basket.class)).isNotSameAs(checkout.first()).isNotSameAs(checkout.second());
    }

    @Test
    void отсутствие_зависимости_обнаруживается_при_создании_контекста() {
        assertThatThrownBy(() -> new MiniContext(ShopConfig.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет бина типа Delivery");
    }

    static class PickupConfig {
        @Bean
        Pickup pickupPoint() {
            return new Pickup();
        }
    }

    @Test
    void при_неоднозначном_поиске_перечисляются_имена_всех_кандидатов() {
        MiniContext context = new MiniContext(DeliveryConfig.class, PickupConfig.class);

        assertThatThrownBy(() -> context.getBean(Delivery.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("courier")
                .hasMessageContaining("pickupPoint");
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
    void при_создании_контекста_показывается_путь_цикла() {
        assertThatThrownBy(() -> new MiniContext(CycleConfig.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("a → b → a");
    }

    static class SelfReferenceConfig {
        @Bean
        @Prototype
        Basket basket(Basket basket) {
            return basket;
        }
    }

    @Test
    void зависимость_прототипа_от_самого_себя_обнаруживается_до_первого_запроса() {
        assertThatThrownBy(() -> new MiniContext(SelfReferenceConfig.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("basket → basket");
    }
}
