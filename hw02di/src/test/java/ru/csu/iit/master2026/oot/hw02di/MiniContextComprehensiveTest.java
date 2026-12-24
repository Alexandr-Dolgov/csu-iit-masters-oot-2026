package ru.csu.iit.master2026.oot.hw02di;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MiniContextComprehensiveTest {

    interface Service {
        String serve();
    }

    static class ServiceImpl implements Service {
        @Override
        public String serve() {
            return "data";
        }
    }

    static class PrototypeCounter {
        private static int count = 0;
        public PrototypeCounter() {
            count++;
        }
        public static int getCount() {
            return count;
        }
    }

    static class A {
        private final B b;
        public A(B b) {
            this.b = b;
        }
        public B getB() {
            return b;
        }
    }

    static class B {
        private final A a;
        public B(A a) {
            this.a = a;
        }
        public A getA() {
            return a;
        }
    }

    static class SelfRef {
        private final SelfRef self;
        public SelfRef(SelfRef self) {
            this.self = self;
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

    static class SelfCycleConfig {
        @Bean
        SelfRef self(SelfRef self) {
            return new SelfRef(self);
        }
    }

    static class PrototypeConfig {
        @Bean
        @Prototype
        PrototypeCounter prototypeCounter() {
            return new PrototypeCounter();
        }
    }

    static class DependentOnPrototypeConfig {
        private final PrototypeCounter p1;
        private final PrototypeCounter p2;

        public DependentOnPrototypeConfig(PrototypeCounter p1, PrototypeCounter p2) {
            this.p1 = p1;
            this.p2 = p2;
        }

        public PrototypeCounter getP1() { return p1; }
        public PrototypeCounter getP2() { return p2; }
    }

    static class DepConfigFixed {
        @Bean
        @Prototype
        PrototypeCounter prototypeCounter() {
            return new PrototypeCounter();
        }

        @Bean
        DependentOnPrototypeConfig dependent(PrototypeCounter p1, PrototypeCounter p2) {
            return new DependentOnPrototypeConfig(p1, p2);
        }
    }

    static class AmbiguousConfig {
        @Bean
        String bean1() {
            return "one";
        }

        @Bean
        String bean2() {
            return "two";
        }
    }

    @interface Logged {}

    static class LoggingPostProcessor implements BeanPostProcessor {
        @Override
        public Object afterInit(Object bean, String name) {
            if (bean.getClass().isAnnotationPresent(Logged.class) || (bean instanceof Service)) {
                return Proxy.newProxyInstance(
                        bean.getClass().getClassLoader(),
                        bean.getClass().getInterfaces(),
                        (proxy, method, args) -> "proxied:" + method.invoke(bean, args)
                );
            }
            return bean;
        }
    }

    static class PostProcessorConfig {
        @Bean
        LoggingPostProcessor loggingPostProcessor() {
            return new LoggingPostProcessor();
        }

        @Bean
        @Logged
        Service service() {
            return new ServiceImpl();
        }
    }

    @Test
    void singletonAndPrototypeBehavior() {
        MiniContext context = new MiniContext(PrototypeConfig.class);
        PrototypeCounter p1 = context.getBean(PrototypeCounter.class);
        PrototypeCounter p2 = context.getBean(PrototypeCounter.class);

        assertThat(p1).isNotSameAs(p2);
    }

    @Test
    void singletonDependingOnPrototypeCreatesFreshPrototypes() {
        MiniContext context = new MiniContext(DepConfigFixed.class);
        DependentOnPrototypeConfig dep = context.getBean(DependentOnPrototypeConfig.class);

        assertThat(dep.getP1()).isNotSameAs(dep.getP2());
    }

    @Test
    void missingBeanThrowsIllegalStateException() {
        MiniContext context = new MiniContext(PrototypeConfig.class);

        assertThatThrownBy(() -> context.getBean(Integer.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Нет бина типа");
    }

    @Test
    void ambiguousCandidatesThrowsIllegalStateException() {
        MiniContext context = new MiniContext(AmbiguousConfig.class);

        assertThatThrownBy(() -> context.getBean(String.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Несколько кандидатов");
    }

    @Test
    void cycleDependencyThrowsIllegalStateExceptionWithCompletePath() {
        assertThatThrownBy(() -> new MiniContext(CycleConfig.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageMatching(".*(a → b → a|b → a → b).*");
    }

    @Test
    void selfCycleDependencyThrowsIllegalStateException() {
        assertThatThrownBy(() -> new MiniContext(SelfCycleConfig.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("self → self");
    }

    @Test
    void beanPostProcessorProxyScenario() {
        MiniContext context = new MiniContext(PostProcessorConfig.class);

        // Getting by interface should succeed and return proxy result
        Service service = context.getBean(Service.class);
        assertThat(service.serve()).isEqualTo("proxied:data");

        // Getting by implementation class should fail (since proxy implements Service, not ServiceImpl directly in a way assignable to ServiceImpl class)
        assertThatThrownBy(() -> context.getBean(ServiceImpl.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Нет бина типа");
    }
}
