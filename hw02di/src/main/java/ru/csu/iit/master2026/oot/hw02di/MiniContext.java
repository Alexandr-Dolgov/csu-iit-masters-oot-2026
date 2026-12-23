package ru.csu.iit.master2026.oot.hw02di;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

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

    private record Definition(Object config, Method method) {
        String name() {
            return method.getName();
        }

        boolean prototype() {
            return method.isAnnotationPresent(Prototype.class);
        }

        boolean processor() {
            return BeanPostProcessor.class.isAssignableFrom(method.getReturnType());
        }
    }

    private final Map<String, Definition> definitions = new TreeMap<>();
    private final Map<String, Object> singletons = new HashMap<>();
    private final List<BeanPostProcessor> processors = new ArrayList<>();
    private final List<String> path = new ArrayList<>();

    public MiniContext(Class<?>... configs) {
        for (Class<?> config : configs) {
            register(config);
        }
        for (Definition definition : definitions.values()) {
            if (definition.processor()) {
                processors.add((BeanPostProcessor) resolve(definition));
            }
        }
        for (Definition definition : definitions.values()) {
            if (!definition.prototype() && !definition.processor()) {
                resolve(definition);
            }
        }
    }

    private void register(Class<?> type) {
        try {
            var constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
            Object config = constructor.newInstance();
            for (Method method : type.getDeclaredMethods()) {
                if (method.isAnnotationPresent(Bean.class)) {
                    method.setAccessible(true);
                    Definition definition = new Definition(config, method);
                    if (definitions.putIfAbsent(definition.name(), definition) != null) {
                        throw new IllegalStateException("Повторное имя бина " + definition.name());
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Не удалось создать конфигурацию " + type.getName(), e);
        }
    }

    /**
     * Бин этого типа или его подтипа. Ни одного — {@link IllegalStateException} с текстом
     * {@code Нет бина типа <Тип>}; больше одного — {@link IllegalStateException}, в тексте имена всех кандидатов.
     */
    public <T> T getBean(Class<T> type) {
        List<Definition> candidates = definitions.values().stream()
                .filter(definition -> type.isAssignableFrom(definition.method().getReturnType()))
                .toList();
        if (candidates.isEmpty()) {
            throw new IllegalStateException("Нет бина типа " + type.getSimpleName());
        }
        if (candidates.size() > 1) {
            throw new IllegalStateException("Несколько бинов типа " + type.getSimpleName() + ": "
                    + candidates.stream().map(Definition::name).toList());
        }
        Object bean = resolve(candidates.getFirst());
        if (!type.isInstance(bean)) {
            throw new IllegalStateException("Нет бина типа " + type.getSimpleName());
        }
        return type.cast(bean);
    }

    private Object resolve(Definition definition) {
        String name = definition.name();
        if (singletons.containsKey(name)) {
            return singletons.get(name);
        }
        int start = path.indexOf(name);
        if (start >= 0) {
            String cycle = String.join(" → ", path.subList(start, path.size())) + " → " + name;
            throw new IllegalStateException("Цикл зависимостей: " + cycle);
        }
        path.add(name);
        try {
            Method method = definition.method();
            Object[] arguments = Arrays.stream(method.getParameterTypes()).map(this::getBean).toArray();
            Object bean = method.invoke(definition.config(), arguments);
            if (!definition.processor()) {
                for (BeanPostProcessor processor : processors) {
                    bean = processor.afterInit(bean, name);
                }
            }
            if (!definition.prototype()) {
                singletons.put(name, bean);
            }
            return bean;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Не удалось создать бин " + name, e);
        } finally {
            path.removeLast();
        }
    }
}
