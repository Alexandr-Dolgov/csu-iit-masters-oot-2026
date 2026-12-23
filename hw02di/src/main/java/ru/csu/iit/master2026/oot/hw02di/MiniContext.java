package ru.csu.iit.master2026.oot.hw02di;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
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

    private record Definition(Object config, Method method, String name, Class<?> type, boolean prototype) {
    }

    private final Map<String, Definition> definitions = new LinkedHashMap<>();
    private final Map<String, Object> instances = new HashMap<>();
    private final List<BeanPostProcessor> postProcessors = new ArrayList<>();
    private final List<String> creating = new ArrayList<>();

    public MiniContext(Class<?>... configs) {
        for (Class<?> configClass : configs) {
            Object config = instantiate(configClass);
            List<Method> beanMethods = new ArrayList<>();
            for (Method method : configClass.getDeclaredMethods()) {
                if (method.isAnnotationPresent(Bean.class)) {
                    method.setAccessible(true);
                    beanMethods.add(method);
                }
            }
            beanMethods.sort(Comparator.comparing(Method::getName));
            for (Method method : beanMethods) {
                Definition definition = new Definition(
                        config,
                        method,
                        method.getName(),
                        method.getReturnType(),
                        method.isAnnotationPresent(Prototype.class));
                definitions.put(definition.name, definition);
            }
        }

        for (Definition definition : definitions.values()) {
            if (isPostProcessor(definition) && !definition.prototype) {
                Object bean = create(definition, false);
                instances.put(definition.name, bean);
                postProcessors.add((BeanPostProcessor) bean);
            }
        }
        for (Definition definition : definitions.values()) {
            if (!definition.prototype && !isPostProcessor(definition)) {
                if (!instances.containsKey(definition.name)) {
                    instances.put(definition.name, create(definition, true));
                }
            }
        }
    }

    /**
     * Бин этого типа или его подтипа. Ни одного — {@link IllegalStateException} с текстом
     * {@code Нет бина типа <Тип>}; больше одного — {@link IllegalStateException}, в тексте имена всех кандидатов.
     */
    public <T> T getBean(Class<T> type) {
        Definition definition = find(type);
        Object bean = resolve(definition);
        return type.cast(bean);
    }

    private Definition find(Class<?> type) {
        List<Definition> candidates = new ArrayList<>();
        for (Definition definition : definitions.values()) {
            if (!type.isAssignableFrom(definition.type)) {
                continue;
            }
            if (!definition.prototype) {
                Object bean = instances.get(definition.name);
                if (bean != null && !type.isInstance(bean)) {
                    continue;
                }
            }
            candidates.add(definition);
        }
        if (candidates.isEmpty()) {
            throw new IllegalStateException("Нет бина типа " + type.getSimpleName());
        }
        if (candidates.size() > 1) {
            String names = candidates.stream().map(Definition::name).sorted().reduce((a, b) -> a + ", " + b).orElse("");
            throw new IllegalStateException("Больше одного бина типа " + type.getSimpleName() + ": " + names);
        }
        return candidates.get(0);
    }

    private Object resolve(Definition definition) {
        if (definition.prototype) {
            return create(definition, true);
        }
        if (!instances.containsKey(definition.name)) {
            instances.put(definition.name, create(definition, true));
        }
        return instances.get(definition.name);
    }

    private Object create(Definition definition, boolean applyPostProcessors) {
        if (creating.contains(definition.name)) {
            int start = creating.indexOf(definition.name);
            throw new IllegalStateException(
                    String.join(" → ", creating.subList(start, creating.size())) + " → " + definition.name);
        }
        creating.add(definition.name);
        try {
            Class<?>[] parameterTypes = definition.method.getParameterTypes();
            Object[] args = new Object[parameterTypes.length];
            for (int i = 0; i < args.length; i++) {
                args[i] = resolve(find(parameterTypes[i]));
            }
            Object bean = definition.method.invoke(definition.config, args);
            if (applyPostProcessors) {
                for (BeanPostProcessor processor : postProcessors) {
                    bean = processor.afterInit(bean, definition.name);
                }
            }
            return bean;
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (e.getCause() instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException("Не удалось создать бин " + definition.name, e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Не удалось создать бин " + definition.name, e);
        } finally {
            creating.remove(creating.size() - 1);
        }
    }

    private static boolean isPostProcessor(Definition definition) {
        return BeanPostProcessor.class.isAssignableFrom(definition.type);
    }

    private static Object instantiate(Class<?> configClass) {
        try {
            Constructor<?> constructor = configClass.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Не удалось создать конфигурацию " + configClass.getSimpleName(), e);
        }
    }
}
