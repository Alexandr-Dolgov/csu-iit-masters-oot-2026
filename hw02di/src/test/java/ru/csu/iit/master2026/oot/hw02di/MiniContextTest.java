package ru.csu.iit.master2026.oot.hw02di;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class MiniContextTest {

    record Pair(StringBuilder first, StringBuilder second) {
    }

    static class Builders {
        @Bean
        @Prototype
        StringBuilder builder() {
            return new StringBuilder();
        }
    }

    static class Pairs {
        @Bean
        Pair pair(StringBuilder first, StringBuilder second) {
            return new Pair(first, second);
        }
    }

    @Test
    void prototypeIsFreshForEachArgumentAndLookup() {
        var context = new MiniContext(Pairs.class, Builders.class);
        var pair = context.getBean(Pair.class);
        assertThat(pair).isSameAs(context.getBean(Pair.class));
        assertThat(pair.first()).isNotSameAs(pair.second());
        var builder = context.getBean(StringBuilder.class);
        assertThat(builder).isNotSameAs(pair.first()).isNotSameAs(context.getBean(StringBuilder.class));
    }

    @Test
    void missingDependencyFailsAtStartup() {
        assertThatIllegalStateException().isThrownBy(() -> new MiniContext(Pairs.class))
                .withMessage("Нет бина типа StringBuilder");
    }

    static class Ambiguous {
        @Bean
        String first() {
            return "a";
        }

        @Bean
        StringBuilder second() {
            return new StringBuilder();
        }
    }

    @Test
    void reportsAllCandidatesByName() {
        var context = new MiniContext(Ambiguous.class);
        assertThatIllegalStateException().isThrownBy(() -> context.getBean(CharSequence.class))
                .withMessageContaining("first").withMessageContaining("second");
    }

    static class Cycle {
        @Bean
        String a(Integer b) {
            return b.toString();
        }

        @Bean
        Integer b(String a) {
            return a.length();
        }
    }

    @Test
    void reportsCycleDuringConstruction() {
        assertThatIllegalStateException().isThrownBy(() -> new MiniContext(Cycle.class))
                .withMessageContaining("a → b → a");
    }

    interface Greeting {
        String text();
    }

    record Client(Greeting greeting) {
    }

    static class Decorated {
        @Bean
        Client client(Greeting greeting) {
            return new Client(greeting);
        }

        @Bean
        Greeting greeting() {
            return () -> "hello";
        }

        @Bean
        BeanPostProcessor wrapper() {
            return (bean, name) -> {
                if (bean instanceof Greeting greeting) {
                    return (Greeting) () -> name + ": " + greeting.text();
                }
                return bean;
            };
        }
    }

    @Test
    void injectedSingletonIsAlreadyProcessed() {
        var context = new MiniContext(Decorated.class);
        Greeting greeting = context.getBean(Greeting.class);
        assertThat(greeting.text()).isEqualTo("greeting: hello");
        assertThat(context.getBean(Client.class).greeting()).isSameAs(greeting);
    }
}
