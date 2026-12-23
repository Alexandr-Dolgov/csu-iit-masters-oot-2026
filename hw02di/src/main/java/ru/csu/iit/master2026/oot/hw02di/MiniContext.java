package ru.csu.iit.master2026.oot.hw02di;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Свой маленький Spring: контейнер, который читает классы конфигурации с методами {@link Bean}.
 *
 * <ul>
 *   <li>объект каждого класса конфигурации создаётся конструктором без параметров;</li>
 *   <li>бин — результат метода с {@link Bean}; имя бина — имя метода; тип — объявленный тип результата;</li>
 *   <li>зависимости бина — параметры метода, контейнер находит их по типу;</li>
 *   <li>бины создаются в конструкторе контекста, по одному экземпляру; с {@link Prototype} — новый
 *       объект на каждый {@link #getBean} и на каждое внедрение;</li>
 *   <li>бины типа {@link BeanPostProcessor} создаются первыми и получают каждый следующий бин;</li>
 *   <li>цикл зависимостей — {@link IllegalStateException} с путём из имён бинов: {@code a → b → a}.</li>
 * </ul>
 */
public final class MiniContext {

    private record BeanDefinition(Object config, Method method) {
        String name() {
            return method.getName();
        }

        Class<?> type() {
            return method.getReturnType();
        }

        boolean prototype() {
            return method.isAnnotationPresent(Prototype.class);
        }

        boolean postProcessor() {
            return BeanPostProcessor.class.isAssignableFrom(type());
        }
    }

    private final List<BeanDefinition> definitions = new ArrayList<>();
    // У каждой регистрации свой экземпляр BeanDefinition. Состояние конфигурации может меняться.
    private final Map<BeanDefinition, Object> singletons = new IdentityHashMap<>();
    private final List<BeanPostProcessor> postProcessors = new ArrayList<>();

    public MiniContext(Class<?>... configs) {
        for (Class<?> config : configs) {
            register(config);
        }
        checkDependencies();
        for (BeanDefinition definition : definitions) {
            if (definition.postProcessor()) {
                postProcessors.add((BeanPostProcessor) getOrCreate(definition));
            }
        }
        for (BeanDefinition definition : definitions) {
            if (!definition.postProcessor() && !definition.prototype()) {
                getOrCreate(definition);
            }
        }
    }

    private void register(Class<?> configType) {
        try {
            var constructor = configType.getDeclaredConstructor();
            constructor.setAccessible(true);
            Object config = constructor.newInstance();
            for (Method method : configType.getDeclaredMethods()) {
                if (method.isAnnotationPresent(Bean.class)) {
                    method.setAccessible(true);
                    definitions.add(new BeanDefinition(config, method));
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Не удалось создать конфигурацию " + configType.getName(), e);
        }
    }

    /**
     * Бин этого типа или его подтипа. Ни одного — {@link IllegalStateException} с текстом
     * {@code Нет бина типа <Тип>}; больше одного — {@link IllegalStateException}, в тексте имена всех кандидатов.
     */
    public <T> T getBean(Class<T> type) {
        Object bean = getOrCreate(findDefinition(type));
        // JDK-прокси может реализовывать интерфейс, но не наследовать класс исходного бина.
        if (!type.isInstance(bean)) {
            throw new IllegalStateException("Нет бина типа " + type.getSimpleName());
        }
        return type.cast(bean);
    }

    private BeanDefinition findDefinition(Class<?> type) {
        List<BeanDefinition> candidates = definitions.stream()
                .filter(definition -> type.isAssignableFrom(definition.type()))
                .toList();
        if (candidates.isEmpty()) {
            throw new IllegalStateException("Нет бина типа " + type.getSimpleName());
        }
        if (candidates.size() > 1) {
            List<String> names = candidates.stream().map(BeanDefinition::name).toList();
            throw new IllegalStateException("Несколько бинов типа " + type.getSimpleName() + ": " + names);
        }
        return candidates.getFirst();
    }

    private void checkDependencies() {
        List<BeanDefinition> roots = definitions.stream()
                .sorted(Comparator.comparing(BeanDefinition::name))
                .toList();
        Set<BeanDefinition> checked = new HashSet<>();
        List<BeanDefinition> path = new ArrayList<>();
        for (BeanDefinition definition : roots) {
            checkDependencies(definition, path, checked);
        }
    }

    private void checkDependencies(BeanDefinition definition, List<BeanDefinition> path,
                                   Set<BeanDefinition> checked) {
        if (checked.contains(definition)) {
            return;
        }
        int start = path.indexOf(definition);
        path.add(definition);
        if (start >= 0) {
            List<String> cycle = path.subList(start, path.size()).stream()
                    .map(BeanDefinition::name)
                    .toList();
            throw new IllegalStateException("Цикл зависимостей: " + String.join(" → ", cycle));
        }
        for (Class<?> type : definition.method().getParameterTypes()) {
            checkDependencies(findDefinition(type), path, checked);
        }
        path.removeLast();
        checked.add(definition);
    }

    private Object getOrCreate(BeanDefinition definition) {
        if (definition.prototype()) {
            return createBean(definition);
        }
        if (!singletons.containsKey(definition)) {
            Object bean = createBean(definition);
            singletons.put(definition, bean);
        }
        return singletons.get(definition);
    }

    private Object createBean(BeanDefinition definition) {
        Method method = definition.method();
        Class<?>[] types = method.getParameterTypes();
        Object[] arguments = new Object[types.length];
        for (int i = 0; i < types.length; i++) {
            arguments[i] = getBean(types[i]);
        }
        Object bean;
        try {
            bean = method.invoke(definition.config(), arguments);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Не удалось создать бин " + definition.name(), e);
        }
        for (BeanPostProcessor processor : postProcessors) {
            bean = processor.afterInit(bean, definition.name());
        }
        return bean;
    }
}
