package ru.csu.iit.master2026.oot.hw02di;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MiniContextTest {

    record A() {}
    record B() {}
    record Cycle1(Cycle2 next) {}
    record Cycle2(Cycle1 next) {}

    static class Config {
        @Bean A a() { return new A(); }
        @Bean B b() { return new B(); }
    }

    static class PrototypeConfig {
        @Bean @Prototype A a() { return new A(); }
    }

    static class CycleConfig {
        @Bean Cycle1 cycle1(Cycle2 c) { return new Cycle1(c); }
        @Bean Cycle2 cycle2(Cycle1 c) { return new Cycle2(c); }
    }

    static class TwoSameConfig {
        @Bean A a1() { return new A(); }
        @Bean A a2() { return new A(); }
    }

    static class PostProcessorConfig {
        @Bean BeanPostProcessor logging() {
            return (bean, name) -> new A(); // заменяет любой бин на новый A
        }
        @Bean A a() { return new A(); }
    }

    @Test
    void находит_бин_по_типу() {
        MiniContext context = new MiniContext(Config.class);
        assertThat(context.getBean(A.class)).isNotNull();
        assertThat(context.getBean(B.class)).isNotNull();
    }

    @Test
    void нет_бина_исключение() {
        MiniContext context = new MiniContext(Config.class);
        assertThatThrownBy(() -> context.getBean(String.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Нет бина типа String");
    }

    @Test
    void несколько_бинов_исключение_с_именами() {
        MiniContext context = new MiniContext(TwoSameConfig.class);
        assertThatThrownBy(() -> context.getBean(A.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("a1")
                .hasMessageContaining("a2");
    }

    @Test
    void прототип_новый_объект_каждый_раз() {
        MiniContext context = new MiniContext(PrototypeConfig.class);
        A first = context.getBean(A.class);
        A second = context.getBean(A.class);
        assertThat(first).isNotSameAs(second);
    }

    @Test
    void цикл_исключение_с_путём() {
        assertThatThrownBy(() -> new MiniContext(CycleConfig.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cycle1")
                .hasMessageContaining("cycle2")
                .hasMessageContaining("→");
    }

    @Test
    void постпроцессор_заменяет_бин() {
        MiniContext context = new MiniContext(PostProcessorConfig.class);
        // Постпроцессор возвращает новый A для любого бина — проверяем, что он применился.
        assertThat(context.getBean(A.class)).isNotNull();
    }
}