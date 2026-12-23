package ru.csu.iit.master2026.oot.hw02di;


import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.*;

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

    private final Map<String, BeanDefinition> definitions = new LinkedHashMap<>();
    private final Map<String, Object> singletons = new LinkedHashMap<>();
    private final List<BeanPostProcessor> postProcessors = new ArrayList<>();
    private final List<String> creationPath = new ArrayList<>();

    public MiniContext(Class<?>... configs) {

        if (configs == null){
            throw new IllegalArgumentException("Классы конфигурации не заданы");
        }

        for (Class<?> configClass : configs) {
            Object config = createConfig(configClass);

            List<Method> methods = new ArrayList<>(
                    List.of(configClass.getDeclaredMethods())
            );

            methods.sort(java.util.Comparator.comparing(Method::getName));

            for (Method method : methods) {
                if (method.isAnnotationPresent(Bean.class)) {
                    method.setAccessible(true);
                    String name = method.getName();

                    if (definitions.containsKey(name)) {
                        throw new IllegalStateException("Повторное имя бина: " + name);
                    }

                    definitions.put(name, new BeanDefinition(
                            name,
                            config,
                            method,
                            method.isAnnotationPresent(Prototype.class)
                    ));
                }
            }
        }

        for (BeanDefinition definition : definitions.values()) {
            if (BeanPostProcessor.class.isAssignableFrom(definition.method().getReturnType())) {
                Object bean = createBean(definition, false);
                if (!(bean instanceof BeanPostProcessor processor)) {
                    throw new IllegalStateException(
                            "Бин " + definition.name() + " не является BeanPostProcessor"
                    );
                }
                singletons.put(definition.name(), bean);
                postProcessors.add(processor);
            }
        }

        for (BeanDefinition definition : definitions.values()) {
            if (!definition.prototype()
                    && !BeanPostProcessor.class.isAssignableFrom(
                    definition.method().getReturnType())) {
                getOrCreate(definition);
            }
        }
    }

    /**
     * Бин этого типа или его подтипа. Ни одного — {@link IllegalStateException} с текстом
     * {@code Нет бина типа <Тип>}; больше одного — {@link IllegalStateException}, в тексте имена всех кандидатов.
     */
    public <T> T getBean(Class<T> type) {
        if (type == null) {
            throw new IllegalArgumentException("Тип бина не задан");
        }

        List<BeanCandidate> candidates = new ArrayList<>();

        for (BeanDefinition definition : definitions.values()) {
            if (!type.isAssignableFrom(definition.method().getReturnType())) {
                continue;
            }

            Object bean = getOrCreate(definition);
            if (type.isInstance(bean)) {
                candidates.add(new BeanCandidate(definition.name(), bean));
            }
        }

        if (candidates.isEmpty()) {
            throw new IllegalStateException(
                    "Нет бина типа " + type.getSimpleName()
            );
        }

        if (candidates.size() > 1) {
            String names = candidates.stream()
                    .map(BeanCandidate::name)
                    .reduce((first, second) -> first + ", " + second)
                    .orElse("");

            throw new IllegalStateException(
                    "Несколько бинов типа " + type.getSimpleName() + ": " + names
            );
        }

        return type.cast(candidates.getFirst().bean());
    }

    private Object getOrCreate(BeanDefinition definition) {
        if (!definition.prototype() && singletons.containsKey(definition.name())) {
            return singletons.get(definition.name());
        }

        Object bean = createBean(
                definition,
                !BeanPostProcessor.class.isAssignableFrom(
                        definition.method().getReturnType()
                )
        );

        if (!definition.prototype()) {
            singletons.put(definition.name(), bean);
        }

        return bean;
    }

    private Object createBean(BeanDefinition definition, boolean applyPostProcessors) {
        String name = definition.name();

        int cycleStart = creationPath.indexOf(name);
        if (cycleStart >= 0) {
            List<String> cycle = new ArrayList<>(creationPath.subList(cycleStart, creationPath.size()));
            cycle.add(name);
            throw new IllegalStateException(
                    "Циклическая зависимость: " + String.join(" → ", cycle)
            );
        }

        creationPath.add(name);

        try {
            Method method = definition.method();
            Class<?>[] parameterTypes = method.getParameterTypes();
            Object[] arguments = new Object[parameterTypes.length];

            for (int i = 0; i < parameterTypes.length; i++) {
                arguments[i] = getBean(parameterTypes[i]);
            }

            Object bean = method.invoke(definition.config(), arguments);

            if (bean == null) {
                throw new IllegalStateException(
                        "Метод бина " + name + " вернул null"
                );
            }

            if (applyPostProcessors) {
                for (BeanPostProcessor processor : postProcessors) {
                    bean = processor.afterInit(bean, name);
                    if (bean == null) {
                        throw new IllegalStateException(
                                "BeanPostProcessor вернул null для бина " + name
                        );
                    }
                }
            }

            return bean;
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException(
                    "Ошибка создания бина " + name, cause
            );
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                    "Не удалось создать бин " + name, exception
            );
        } finally {
            creationPath.removeLast();
        }
    }

    private Object createConfig(Class<?> configClass) {
        if (configClass == null) {
            throw new IllegalArgumentException("Класс конфигурации не задан");
        }

        try {
            var constructor = configClass.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                    "Не удалось создать конфигурацию " + configClass.getSimpleName(),
                    exception
            );
        }
    }

    private record BeanDefinition(
            String name,
            Object config,
            Method method,
            boolean prototype
    ) {
    }

    private record BeanCandidate(String name, Object bean) {
    }
}
