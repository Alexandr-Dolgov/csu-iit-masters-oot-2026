package ru.csu.iit.master2026.oot.hw02di;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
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

    private final Map<String, Definition> definitions = new LinkedHashMap<>();
    private final Map<String, Object> singletons = new HashMap<>();
    private final List<BeanPostProcessor> processors = new ArrayList<>();
    private final Deque<String> creating = new ArrayDeque<>();

    public MiniContext(Class<?>... configs) {
        for (Class<?> configClass : configs) {
            Object config = newConfig(configClass);
            Method[] methods = configClass.getDeclaredMethods();
            Arrays.sort(methods, (a, b) -> a.getName().compareTo(b.getName()));
            for (Method method : methods) {
                if (!method.isAnnotationPresent(Bean.class)) {
                    continue;
                }
                method.setAccessible(true);
                Definition definition = new Definition(config, method,
                        method.isAnnotationPresent(Prototype.class));
                if (definitions.putIfAbsent(method.getName(), definition) != null) {
                    throw new IllegalStateException("Два бина с именем " + method.getName());
                }
            }
        }

        checkCycles();
        for (Definition definition : definitions.values()) {
            if (isProcessor(definition)) {
                processors.add((BeanPostProcessor) create(definition));
            }
        }
        for (Definition definition : definitions.values()) {
            if (!definition.prototype && !isProcessor(definition)) {
                create(definition);
            }
        }
    }

    /**
     * Бин этого типа или его подтипа. Ни одного — {@link IllegalStateException} с текстом
     * {@code Нет бина типа <Тип>}; больше одного — {@link IllegalStateException}, в тексте имена всех кандидатов.
     */
    public <T> T getBean(Class<T> type) {
        Definition definition = uniqueDefinition(type);
        Object bean = create(definition);
        if (!type.isInstance(bean)) {
            throw new IllegalStateException("Нет бина типа " + type.getSimpleName());
        }
        return type.cast(bean);
    }

    private Definition uniqueDefinition(Class<?> type) {
        List<Definition> matches = definitions.values().stream()
                .filter(definition -> type.isAssignableFrom(definition.method.getReturnType()))
                .toList();
        if (matches.isEmpty()) {
            throw new IllegalStateException("Нет бина типа " + type.getSimpleName());
        }
        if (matches.size() > 1) {
            throw new IllegalStateException("Несколько бинов типа " + type.getSimpleName() + ": "
                    + String.join(", ", matches.stream().map(Definition::name).toList()));
        }
        return matches.getFirst();
    }

    private Object create(Definition definition) {
        if (!definition.prototype && singletons.containsKey(definition.name())) {
            return singletons.get(definition.name());
        }
        if (creating.contains(definition.name())) {
            throw cycle(definition.name(), creating);
        }
        creating.addLast(definition.name());
        try {
            Class<?>[] types = definition.method.getParameterTypes();
            Object[] args = new Object[types.length];
            for (int i = 0; i < types.length; i++) {
                args[i] = getBean(types[i]);
            }
            Object bean = invoke(definition, args);
            if (bean == null) {
                throw new IllegalStateException("Бин " + definition.name() + " вернул null");
            }
            if (!isProcessor(definition)) {
                for (BeanPostProcessor processor : processors) {
                    bean = processor.afterInit(bean, definition.name());
                }
            }
            if (!definition.prototype) {
                singletons.put(definition.name(), bean);
            }
            return bean;
        } finally {
            creating.removeLast();
        }
    }

    private static Object invoke(Definition definition, Object[] args) {
        try {
            return definition.method.invoke(definition.config, args);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException("Не удалось создать бин " + definition.name(), e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Не удалось создать бин " + definition.name(), e);
        }
    }

    private static Object newConfig(Class<?> type) {
        try {
            Constructor<?> constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Не удалось создать конфигурацию " + type.getSimpleName(), e);
        }
    }

    private static boolean isProcessor(Definition definition) {
        return BeanPostProcessor.class.isAssignableFrom(definition.method.getReturnType());
    }

    /** Проверяем и прототипы: циклы должны обнаруживаться уже в конструкторе. */
    private void checkCycles() {
        Map<String, Boolean> visited = new HashMap<>();
        Deque<String> path = new ArrayDeque<>();
        for (Definition definition : definitions.values()) {
            checkCycles(definition, visited, path);
        }
    }

    private void checkCycles(Definition definition, Map<String, Boolean> visited, Deque<String> path) {
        if (path.contains(definition.name())) {
            throw cycle(definition.name(), path);
        }
        if (visited.containsKey(definition.name())) {
            return;
        }
        path.addLast(definition.name());
        for (Class<?> parameter : definition.method.getParameterTypes()) {
            List<Definition> candidates = definitions.values().stream()
                    .filter(candidate -> parameter.isAssignableFrom(candidate.method.getReturnType())).toList();
            if (candidates.size() == 1) {
                checkCycles(candidates.getFirst(), visited, path);
            }
        }
        path.removeLast();
        visited.put(definition.name(), true);
    }

    private static IllegalStateException cycle(String name, Deque<String> path) {
        List<String> names = new ArrayList<>(path);
        return new IllegalStateException(String.join(" → ", names.subList(names.indexOf(name), names.size()))
                + " → " + name);
    }

    private record Definition(Object config, Method method, boolean prototype) {
        String name() {
            return method.getName();
        }
    }
}
