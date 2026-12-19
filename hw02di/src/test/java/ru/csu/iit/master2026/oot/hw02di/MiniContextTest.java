package ru.csu.iit.master2026.oot.hw02di;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MiniContextTest {

    record Stock(int count) {
    }

    record Shop(Stock stock) {
    }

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
    void createsSingletonsEagerlyAndInjectsTheSameInstance() {
        MiniContext context = new MiniContext(ShopConfig.class);
        Shop shop = context.getBean(Shop.class);

        assertThat(shop.stock()).isSameAs(context.getBean(Stock.class));
        assertThat(context.getBean(Shop.class)).isSameAs(shop);
    }

    record Ticket(int number) {
    }

    static class PrototypeConfig {

        static final AtomicInteger next = new AtomicInteger();

        @Bean
        @Prototype
        Ticket ticket() {
            return new Ticket(next.incrementAndGet());
        }

        @Bean
        @Prototype
        ShopWithTicket shopWithTicket(Ticket ticket) {
            return new ShopWithTicket(ticket);
        }
    }

    record ShopWithTicket(Ticket ticket) {
    }

    @Test
    void makesNewPrototypesForLookupsAndDependencyInjection() {
        PrototypeConfig.next.set(0);
        MiniContext context = new MiniContext(PrototypeConfig.class);
        assertThat(PrototypeConfig.next.get()).isZero();

        Ticket first = context.getBean(Ticket.class);
        Ticket second = context.getBean(Ticket.class);
        ShopWithTicket one = context.getBean(ShopWithTicket.class);
        ShopWithTicket two = context.getBean(ShopWithTicket.class);

        assertThat(first).isNotSameAs(second);
        assertThat(one).isNotSameAs(two);
        assertThat(one.ticket()).isNotSameAs(two.ticket());
        assertThat(PrototypeConfig.next.get()).isEqualTo(4);
    }

    static class MissingConfig {

        @Bean
        Shop shop(Stock stock) {
            return new Shop(stock);
        }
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
    void reportsMissingAndAmbiguousBeans() {
        assertThatThrownBy(() -> new MiniContext(MissingConfig.class))
                .isInstanceOf(IllegalStateException.class).hasMessage("Нет бина типа Stock");

        MiniContext context = new MiniContext(AmbiguousConfig.class);
        assertThatThrownBy(() -> context.getBean(String.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("first", "second");
        assertThatThrownBy(() -> context.getBean(Integer.class))
                .isInstanceOf(IllegalStateException.class).hasMessage("Нет бина типа Integer");
    }

    record A(B b) {
    }

    record B(A a) {
    }

    static class CycleConfig {

        @Bean
        @Prototype
        A a(B b) {
            return new A(b);
        }

        @Bean
        @Prototype
        B b(A a) {
            return new B(a);
        }
    }

    @Test
    void detectsEvenPrototypeCyclesWhenConstructingTheContext() {
        assertThatThrownBy(() -> new MiniContext(CycleConfig.class))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("a → b → a");
    }

    interface Greeting {
        String say();
    }

    static final class GreetingService implements Greeting {
        @Override
        public String say() {
            return "Привет";
        }
    }

    record GreetingClient(Greeting greeting) {
    }

    static class ProcessorConfig {

        static final List<String> seen = new ArrayList<>();

        @Bean
        BeanPostProcessor logging() {
            return (bean, name) -> {
                seen.add(name);
                if (!(bean instanceof Greeting)) {
                    return bean;
                }
                return Proxy.newProxyInstance(bean.getClass().getClassLoader(),
                        new Class<?>[]{Greeting.class}, (proxy, method, args) -> method.invoke(bean, args));
            };
        }

        @Bean
        GreetingService greeting() {
            return new GreetingService();
        }

        @Bean
        GreetingClient client(Greeting greeting) {
            return new GreetingClient(greeting);
        }
    }

    @Test
    void createsPostProcessorsFirstAndInjectsProxiesByTheirInterfaces() {
        ProcessorConfig.seen.clear();
        MiniContext context = new MiniContext(ProcessorConfig.class);
        Greeting greeting = context.getBean(Greeting.class);

        assertThat(Proxy.isProxyClass(greeting.getClass())).isTrue();
        assertThat(greeting.say()).isEqualTo("Привет");
        assertThat(context.getBean(GreetingClient.class).greeting()).isSameAs(greeting);
        assertThat(ProcessorConfig.seen).containsExactlyInAnyOrder("client", "greeting");
        assertThatThrownBy(() -> context.getBean(GreetingService.class))
                .isInstanceOf(IllegalStateException.class).hasMessage("Нет бина типа GreetingService");
    }
}
