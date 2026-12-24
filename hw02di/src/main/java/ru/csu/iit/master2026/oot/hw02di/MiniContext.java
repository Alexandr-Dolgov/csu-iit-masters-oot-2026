package ru.csu.iit.master2026.oot.hw02di;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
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

    private record BeanDefinition(
            String name,
            Object config,
            Method method,
            boolean prototype
    ) {}

    private final Map<String, BeanDefinition> definitions =
            new LinkedHashMap<>();

    private final Map<String, Object> singletons =
            new LinkedHashMap<>();

    private final List<BeanPostProcessor> postProcessors =
            new ArrayList<>();

    private final Deque<String> creationPath =
            new ArrayDeque<>();

    public MiniContext(Class<?>... configs) {
        try {
            for (Class<?> configClass : configs) {
                Constructor<?> constructor =
                        configClass.getDeclaredConstructor();

                constructor.setAccessible(true);

                Object config = constructor.newInstance();

                for (Method method : configClass.getDeclaredMethods()) {
                    if (method.isAnnotationPresent(Bean.class)) {

                        String name = method.getName();

                        if (definitions.containsKey(name)) {
                            throw new IllegalStateException(
                                    "Повторное имя бина: " + name
                            );
                        }

                        boolean prototype =
                                method.isAnnotationPresent(Prototype.class);

                        method.setAccessible(true);

                        definitions.put(
                                name,
                                new BeanDefinition(
                                        name,
                                        config,
                                        method,
                                        prototype
                                )
                        );
                    }
                }
            }

            initialize();

        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "Не удалось создать контекст",
                    e
            );
        }
    }

    public <T> T getBean(Class<T> type) {

        List<BeanDefinition> candidates = definitions.values()
                .stream()
                .filter(definition ->
                        type.isAssignableFrom(
                                definition.method().getReturnType()
                        )
                )
                .toList();

        if (candidates.isEmpty()) {
            throw new IllegalStateException(
                    "Нет бина типа " + type.getSimpleName()
            );
        }

        if (candidates.size() > 1) {
            List<String> names = candidates.stream()
                    .map(BeanDefinition::name)
                    .toList();

            throw new IllegalStateException(
                    "Несколько бинов типа " + type.getSimpleName()
                            + ": " + String.join(", ", names)
            );
        }

        BeanDefinition definition = candidates.get(0);
        String name = definition.name();

        if (definition.prototype()) {
            return type.cast(createBean(definition));
        }

        if (!singletons.containsKey(name)) {
            singletons.put(name, createBean(definition));
        }

        return type.cast(singletons.get(name));
    }

    private Object createBean(BeanDefinition definition) {

        String name = definition.name();

        if (creationPath.contains(name)) {
            List<String> path = new ArrayList<>(creationPath);
            path.add(name);

            throw new IllegalStateException(
                    "Циклическая зависимость: "
                            + String.join(" → ", path)
            );
        }

        creationPath.addLast(name);

        try {
            Method method = definition.method();

            Class<?>[] parameterTypes = method.getParameterTypes();

            Object[] arguments = new Object[parameterTypes.length];

            for (int i = 0; i < parameterTypes.length; i++) {
                arguments[i] = getBean(parameterTypes[i]);
            }

            Object bean = method.invoke(
                    definition.config(),
                    arguments
            );

            if (bean == null
                    || !method.getReturnType().isInstance(bean)) {

                throw new IllegalStateException(
                        "Некорректный результат создания бина: " + name
                );
            }

            for (BeanPostProcessor processor : postProcessors) {
                bean = processor.afterInit(bean, name);

                if (bean == null
                        || !method.getReturnType().isInstance(bean)) {

                    throw new IllegalStateException(
                            "Постпроцессор вернул некорректный бин: "
                                    + name
                    );
                }
            }

            return bean;

        } catch (InvocationTargetException e) {
            throw new IllegalStateException(
                    "Ошибка при создании бина: " + name,
                    e.getCause()
            );

        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "Не удалось создать бин: " + name,
                    e
            );

        } finally {
            creationPath.removeLast();
        }
    }

    private void initialize() {

        // Сначала создаём все BeanPostProcessor.
        for (BeanDefinition definition : definitions.values()) {

            if (BeanPostProcessor.class.isAssignableFrom(
                    definition.method().getReturnType())) {

                Object processor = createBean(definition);

                postProcessors.add((BeanPostProcessor) processor);

                if (!definition.prototype()) {
                    singletons.put(definition.name(), processor);
                }
            }
        }

        // Затем создаём остальные Singleton-бины.
        for (BeanDefinition definition : definitions.values()) {

            if (!definition.prototype()
                    && !BeanPostProcessor.class.isAssignableFrom(
                    definition.method().getReturnType())) {

                if (!singletons.containsKey(definition.name())) {
                    singletons.put(
                            definition.name(),
                            createBean(definition)
                    );
                }
            }
        }
    }
}
