package ru.csu.iit.master2026.oot.hw02di;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    }

    private final List<BeanDefinition> definitions = new ArrayList<>();
    private final Map<BeanDefinition, Object> singletons = new HashMap<>();

    public MiniContext(Class<?>... configs) {
        for (Class<?> config : configs) {
            register(config);
        }
        for (BeanDefinition definition : definitions) {
            if (!definition.prototype()) {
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
        return type.cast(getOrCreate(candidates.getFirst()));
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
        try {
            return method.invoke(definition.config(), arguments);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Не удалось создать бин " + definition.name(), e);
        }
    }
}
