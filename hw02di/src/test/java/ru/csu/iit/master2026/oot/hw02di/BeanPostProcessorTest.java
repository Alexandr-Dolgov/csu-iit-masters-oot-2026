package ru.csu.iit.master2026.oot.hw02di;

import org.junit.jupiter.api.Test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BeanPostProcessorTest {

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    @interface Logged {
    }

    interface PriceService {
        int price(String item);
    }

    @Logged
    static class Warehouse implements PriceService {
        @Override
        public int price(String item) {
            return switch (item) {
                case "чайник" -> 2490;
                case "кружка" -> 350;
                default -> throw new IllegalArgumentException("Неизвестный товар: " + item);
            };
        }
    }

    record Shop(PriceService prices) {
    }

    static class ShopConfig {
        @Bean
        Warehouse warehouse() {
            return new Warehouse();
        }

        @Bean
        Shop shop(PriceService prices) {
            return new Shop(prices);
        }
    }

    static class LoggingPostProcessor implements BeanPostProcessor {
        final List<String> processed = new ArrayList<>();
        final List<String> log = new ArrayList<>();

        @Override
        public Object afterInit(Object bean, String name) {
            processed.add(name);
            Class<?> type = bean.getClass();
            if (!type.isAnnotationPresent(Logged.class)) {
                return bean;
            }
            return Proxy.newProxyInstance(type.getClassLoader(), type.getInterfaces(), (proxy, method, args) -> {
                String arguments = args == null ? "" : Arrays.stream(args)
                        .map(String::valueOf).collect(Collectors.joining(", "));
                log.add(method.getName() + "(" + arguments + ")");
                try {
                    return method.invoke(bean, args);
                } catch (InvocationTargetException e) {
                    throw e.getCause();
                }
            });
        }
    }

    static class LoggingConfig {
        @Bean
        LoggingPostProcessor logging() {
            return new LoggingPostProcessor();
        }
    }

    @Test
    void постпроцессор_из_последней_конфигурации_обрабатывает_каждый_singleton_один_раз() {
        MiniContext context = new MiniContext(ShopConfig.class, LoggingConfig.class);
        LoggingPostProcessor processor = context.getBean(LoggingPostProcessor.class);

        assertThat(processor.processed).containsExactly("warehouse", "shop");
        context.getBean(Shop.class);
        context.getBean(PriceService.class);
        assertThat(processor.processed).containsExactly("warehouse", "shop");
    }

    @Test
    void магазин_получает_тот_же_прокси_что_и_клиент_контейнера() {
        MiniContext context = new MiniContext(ShopConfig.class, LoggingConfig.class);

        Shop shop = context.getBean(Shop.class);
        PriceService prices = context.getBean(PriceService.class);

        assertThat(shop.getClass()).isEqualTo(Shop.class);
        assertThat(Proxy.isProxyClass(prices.getClass())).isTrue();
        assertThat(shop.prices()).isSameAs(prices);
    }

    @Test
    void прокси_возвращает_цены_и_записывает_вызовы_по_порядку() {
        MiniContext context = new MiniContext(ShopConfig.class, LoggingConfig.class);
        PriceService prices = context.getBean(Shop.class).prices();

        int total = prices.price("чайник") + prices.price("кружка") + prices.price("кружка");

        assertThat(total).isEqualTo(3190);
        assertThat(context.getBean(LoggingPostProcessor.class).log)
                .containsExactly("price(чайник)", "price(кружка)", "price(кружка)");
    }

    @Test
    void прокси_нельзя_получить_по_классу_склада() {
        MiniContext context = new MiniContext(ShopConfig.class, LoggingConfig.class);

        assertThatThrownBy(() -> context.getBean(Warehouse.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет бина типа Warehouse");
    }

    @Test
    void прокси_передаёт_исключение_склада_и_записывает_неудачный_вызов() {
        MiniContext context = new MiniContext(ShopConfig.class, LoggingConfig.class);
        PriceService prices = context.getBean(PriceService.class);

        assertThatThrownBy(() -> prices.price("ноутбук"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Неизвестный товар: ноутбук");
        assertThat(context.getBean(LoggingPostProcessor.class).log).containsExactly("price(ноутбук)");
    }

    record Ticket(String text) {
    }

    static class TicketConfig {
        @Bean
        @Prototype
        Ticket ticket() {
            return new Ticket("Заказ");
        }
    }

    static class FirstConfig {
        @Bean
        BeanPostProcessor first() {
            return (bean, name) -> bean instanceof Ticket ticket ? new Ticket(ticket.text() + " принят") : bean;
        }
    }

    static class SecondConfig {
        @Bean
        BeanPostProcessor second() {
            return (bean, name) -> bean instanceof Ticket ticket ? new Ticket(ticket.text() + "!") : bean;
        }
    }

    @Test
    void каждый_прототип_проходит_цепочку_постпроцессоров() {
        MiniContext context = new MiniContext(TicketConfig.class, FirstConfig.class, SecondConfig.class);

        Ticket first = context.getBean(Ticket.class);
        Ticket second = context.getBean(Ticket.class);

        assertThat(first.text()).isEqualTo("Заказ принят!");
        assertThat(second).isEqualTo(first).isNotSameAs(first);
    }
}
