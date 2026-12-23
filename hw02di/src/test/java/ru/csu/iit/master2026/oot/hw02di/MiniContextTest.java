package ru.csu.iit.master2026.oot.hw02di;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MiniContextTest {

    record Stock(int items) {
    }

    record Shop(Stock stock) {
    }

    record Item(int number) {
    }

    record First(Item item) {
    }

    record Second(Item item) {
    }

    record A(B b) {
    }

    record B(A a) {
    }

    record Entry(NodeA nodeA) {
    }

    record NodeA(NodeB nodeB) {
    }

    record NodeB(NodeA nodeA) {
    }

    interface Greeter {
        String greet();
    }

    static class RussianGreeter implements Greeter {
        @Override
        public String greet() {
            return "привет";
        }
    }

    static class EagerConfig {
        static final List<String> created = new ArrayList<>();

        @Bean
        Stock stock() {
            created.add("stock");
            return new Stock(1);
        }

        @Bean
        Shop shop(Stock stock) {
            created.add("shop");
            return new Shop(stock);
        }
    }

    static class PrototypeConfig {
        @Bean
        @Prototype
        Item item() {
            return new Item(1);
        }

        @Bean
        First first(Item item) {
            return new First(item);
        }

        @Bean
        Second second(Item item) {
            return new Second(item);
        }
    }

    static class TwoConfig {
        @Bean
        Object first() {
            return "one";
        }

        @Bean
        Object second() {
            return "two";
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

    static class PostProcessorConfig {
        static final List<String> seen = new ArrayList<>();

        @Bean
        BeanPostProcessor postProcessor() {
            return (bean, name) -> {
                seen.add(name);
                if (name.equals("greeter")) {
                    return (Greeter) () -> "обёрнут";
                }
                return bean;
            };
        }

        @Bean
        Greeter greeter() {
            return () -> "привет";
        }
    }

    static class PrefixedCycleConfig {
        @Bean
        Entry entry(NodeA nodeA) {
            return new Entry(nodeA);
        }

        @Bean
        NodeA nodeA(NodeB nodeB) {
            return new NodeA(nodeB);
        }

        @Bean
        NodeB nodeB(NodeA nodeA) {
            return new NodeB(nodeA);
        }
    }

    static class ProxyConfig {
        @Bean
        BeanPostProcessor postProcessor() {
            return (bean, name) -> name.equals("greeter")
                    ? Proxy.newProxyInstance(
                            Greeter.class.getClassLoader(),
                            new Class<?>[]{Greeter.class},
                            (proxy, method, args) -> "обёрнут")
                    : bean;
        }

        @Bean
        RussianGreeter greeter() {
            return new RussianGreeter();
        }
    }

    static class StockOnlyConfig {
        @Bean
        Stock stock() {
            return new Stock(5);
        }
    }

    static class ShopOnlyConfig {
        @Bean
        Shop shop(Stock stock) {
            return new Shop(stock);
        }
    }

    static class MissingConfig {
        @Bean
        Shop shop(Stock stock) {
            return new Shop(stock);
        }
    }

    @Test
    void синглтоны_создаются_в_конструкторе() {
        EagerConfig.created.clear();

        new MiniContext(EagerConfig.class);

        assertThat(EagerConfig.created).containsExactly("stock", "shop");
    }

    @Test
    void прототип_новый_на_каждый_вызов_и_внедрение() {
        MiniContext context = new MiniContext(PrototypeConfig.class);

        Item first = context.getBean(Item.class);
        Item second = context.getBean(Item.class);

        assertThat(first).isNotSameAs(second);
        assertThat(context.getBean(First.class).item()).isNotSameAs(context.getBean(Second.class).item());
        assertThat(context.getBean(First.class).item()).isNotSameAs(first);
    }

    @Test
    void нет_бина_ошибка_с_типом() {
        MiniContext context = new MiniContext(EagerConfig.class);

        assertThatThrownBy(() -> context.getBean(String.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет бина типа String");
    }

    @Test
    void несколько_бинов_ошибка_с_именами() {
        MiniContext context = new MiniContext(TwoConfig.class);

        assertThatThrownBy(() -> context.getBean(Object.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("first")
                .hasMessageContaining("second");
        assertThatThrownBy(() -> context.getBean(String.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет бина типа String");
    }

    @Test
    void цикл_ловится_в_конструкторе_с_путём() {
        assertThatThrownBy(() -> new MiniContext(CycleConfig.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("a → b → a");
    }

    @Test
    void цикл_с_префиксом_показывает_только_путь_цикла() {
        assertThatThrownBy(() -> new MiniContext(PrefixedCycleConfig.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("nodeA → nodeB → nodeA");
    }

    @Test
    void постпроцессор_создаётся_первым_и_заменяет_бин() {
        PostProcessorConfig.seen.clear();

        MiniContext context = new MiniContext(PostProcessorConfig.class);

        assertThat(context.getBean(Greeter.class).greet()).isEqualTo("обёрнут");
        assertThat(PostProcessorConfig.seen).containsExactly("greeter");
    }

    @Test
    void прокси_находится_по_интерфейсу_но_не_по_классу() {
        MiniContext context = new MiniContext(ProxyConfig.class);

        assertThat(context.getBean(Greeter.class).greet()).isEqualTo("обёрнут");
        assertThatThrownBy(() -> context.getBean(RussianGreeter.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет бина типа RussianGreeter");
    }

    @Test
    void две_конфигурации_и_тот_же_синглтон() {
        MiniContext context = new MiniContext(StockOnlyConfig.class, ShopOnlyConfig.class);

        Stock stock = context.getBean(Stock.class);

        assertThat(context.getBean(Shop.class).stock()).isSameAs(stock);
        assertThat(context.getBean(Stock.class)).isSameAs(stock);
    }

    @Test
    void отсутствующая_зависимость_ошибка_в_конструкторе() {
        assertThatThrownBy(() -> new MiniContext(MissingConfig.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет бина типа Stock");
    }
}
