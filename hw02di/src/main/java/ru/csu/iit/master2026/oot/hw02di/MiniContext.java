package ru.csu.iit.master2026.oot.hw02di;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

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

    /** Рецепт бина: какой метод какого объекта конфигурации вызвать. */
    private record Definition(Object config, Method method) {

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

    private final List<Definition> definitions = new ArrayList<>();
    private final Map<Definition, Object> singletons = new HashMap<>();
    private final List<BeanPostProcessor> postProcessors = new ArrayList<>();

    /** Три шага: собрать рецепты, проверить связи, создать бины — сначала постпроцессоры. */
    public MiniContext(Class<?>... configs) {
        for (Class<?> config : configs) {
            register(config);
        }
        // Порядок методов в отражении не определён; по имени — одинаковый при каждом запуске
        definitions.sort(Comparator.comparing(Definition::name));

        Set<Definition> checked = new HashSet<>();
        definitions.forEach(definition -> checkWiring(definition, new ArrayList<>(), checked));

        definitions.stream().filter(Definition::postProcessor).forEach(this::instance);
        definitions.stream().filter(definition -> !definition.prototype()).forEach(this::instance);
    }

    /**
     * Бин этого типа или его подтипа. Ни одного — {@link IllegalStateException} с текстом
     * {@code Нет бина типа <Тип>}; больше одного — {@link IllegalStateException}, в тексте имена всех кандидатов.
     */
    public <T> T getBean(Class<T> type) {
        return type.cast(resolve(type));
    }

    private void register(Class<?> config) {
        Object instance;
        try {
            Constructor<?> constructor = config.getDeclaredConstructor();
            constructor.setAccessible(true);
            instance = constructor.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "Конфигурации " + config.getSimpleName() + " нужен конструктор без параметров", e);
        }
        for (Method method : config.getDeclaredMethods()) {
            if (method.isAnnotationPresent(Bean.class) && !method.isBridge()) {
                method.setAccessible(true);
                definitions.add(new Definition(instance, method));
            }
        }
    }

    /** Обход зависимостей в глубину: бин, который уже есть на текущем пути, — цикл. */
    private void checkWiring(Definition definition, List<Definition> path, Set<Definition> checked) {
        int start = path.indexOf(definition);
        path.add(definition);
        if (start >= 0) {
            throw new IllegalStateException("Цикл зависимостей: " + path.subList(start, path.size()).stream()
                    .map(Definition::name)
                    .collect(Collectors.joining(" → ")));
        }
        if (!checked.contains(definition)) {
            for (Class<?> dependency : definition.method().getParameterTypes()) {
                checkWiring(find(dependency), path, checked);
            }
            checked.add(definition);
        }
        path.removeLast();
    }

    private Object resolve(Class<?> type) {
        Object bean = instance(find(type));
        // Постпроцессор мог подменить бин на прокси: тот реализует интерфейсы, но это уже не тот класс
        if (!type.isInstance(bean)) {
            throw noBean(type);
        }
        return bean;
    }

    private Definition find(Class<?> type) {
        List<Definition> candidates = definitions.stream()
                .filter(definition -> type.isAssignableFrom(definition.type()))
                .toList();
        if (candidates.isEmpty()) {
            throw noBean(type);
        }
        if (candidates.size() > 1) {
            throw new IllegalStateException("Бинов типа " + type.getSimpleName() + " несколько: "
                    + candidates.stream().map(Definition::name).collect(Collectors.joining(", ")));
        }
        return candidates.getFirst();
    }

    private static IllegalStateException noBean(Class<?> type) {
        return new IllegalStateException("Нет бина типа " + type.getSimpleName());
    }

    private Object instance(Definition definition) {
        Object existing = singletons.get(definition);
        if (existing != null) {
            return existing;
        }
        Object bean = create(definition);
        if (!definition.prototype()) {
            singletons.put(definition, bean);
        }
        if (bean instanceof BeanPostProcessor processor && definition.postProcessor()) {
            postProcessors.add(processor);
        }
        return bean;
    }

    private Object create(Definition definition) {
        Object[] dependencies = Arrays.stream(definition.method().getParameterTypes())
                .map(this::resolve)
                .toArray();
        Object bean;
        try {
            bean = definition.method().invoke(definition.config(), dependencies);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Не удалось создать бин " + definition.name(), e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Нет доступа к методу бина " + definition.name(), e);
        }
        for (BeanPostProcessor processor : postProcessors) {
            bean = processor.afterInit(bean, definition.name());
        }
        if (bean == null) {
            throw new IllegalStateException("Бин " + definition.name() + " — null");
        }
        return bean;
    }
}
