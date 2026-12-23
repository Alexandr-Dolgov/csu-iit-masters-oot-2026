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
import java.util.Objects;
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

    private record BeanDef(
            String name,
            Object configInstance,
            Method factoryMethod,
            Class<?> returnType,
            boolean prototype,
            boolean postProcessor
    ) {
        Object invoke(Object[] args) {
            try {
                factoryMethod.setAccessible(true);
                return factoryMethod.invoke(configInstance, args);
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause();
                if (cause instanceof RuntimeException re) {
                    throw re;
                }
                throw new IllegalStateException("Ошибка при создании бина '" + name + "'", cause);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Не удалось вызвать @Bean метод '" + name + "'", e);
            }
        }
    }

    private final List<BeanDef> definitions = new ArrayList<>();
    private final Map<String, BeanDef> byName = new LinkedHashMap<>();
    private final Map<String, Object> singletons = new LinkedHashMap<>();
    private final List<BeanPostProcessor> postProcessors = new ArrayList<>();
    private final Deque<String> building = new ArrayDeque<>();

    public MiniContext(Class<?>... configs) {
        Objects.requireNonNull(configs, "configs не должен быть null");

        for (Class<?> configClass : configs) {
            Object configInstance = instantiateConfig(configClass);
            for (Method method : configClass.getDeclaredMethods()) {
                if (!method.isAnnotationPresent(Bean.class)) {
                    continue;
                }
                String name = method.getName();
                if (byName.containsKey(name)) {
                    throw new IllegalStateException("Дублирующееся имя бина: " + name);
                }
                Class<?> returnType = method.getReturnType();
                boolean prototype = method.isAnnotationPresent(Prototype.class);
                boolean postProcessor = BeanPostProcessor.class.isAssignableFrom(returnType);

                BeanDef def = new BeanDef(name, configInstance, method, returnType, prototype, postProcessor);
                definitions.add(def);
                byName.put(name, def);
            }
        }

        for (BeanDef def : definitions) {
            if (def.postProcessor() && !def.prototype()) {
                Object created = getOrCreateSingleton(def);
                postProcessors.add((BeanPostProcessor) created);
            }
        }

        for (BeanDef def : definitions) {
            if (!def.prototype() && !singletons.containsKey(def.name())) {
                getOrCreateSingleton(def);
            }
        }
    }

    /**
     * Бин этого типа или его подтипа. Ни одного — {@link IllegalStateException} с текстом
     * {@code Нет бина типа <Тип>}; больше одного — {@link IllegalStateException}, в тексте имена всех кандидатов.
     */
    public <T> T getBean(Class<T> type) {
        Objects.requireNonNull(type, "type не должен быть null");

        List<BeanDef> matches = definitions.stream()
                .filter(def -> type.isAssignableFrom(def.returnType()))
                .toList();

        if (matches.isEmpty()) {
            throw new IllegalStateException("Нет бина типа " + type.getName());
        }
        if (matches.size() > 1) {
            String names = matches.stream()
                    .map(BeanDef::name)
                    .collect(Collectors.joining(", "));
            throw new IllegalStateException(
                    "Найдено несколько бинов типа " + type.getName() + ": " + names);
        }

        BeanDef def = matches.getFirst();
        Object instance = def.prototype() ? createPrototype(def) : getOrCreateSingleton(def);
        return type.cast(instance);
    }

    private Object getOrCreateSingleton(BeanDef def) {
        if (singletons.containsKey(def.name())) {
            return singletons.get(def.name());
        }
        Object created = createInstance(def);
        singletons.put(def.name(), created);
        return created;
    }

    private Object createPrototype(BeanDef def) {
        return createInstance(def);
    }

    private Object createInstance(BeanDef def) {
        if (building.contains(def.name())) {
            List<String> cycle = new ArrayList<>(building);
            cycle.add(def.name());
            throw new IllegalStateException(
                    "Обнаружен цикл зависимостей: " + String.join(" -> ", cycle));
        }

        building.addLast(def.name());
        try {
            Class<?>[] paramTypes = def.factoryMethod().getParameterTypes();
            Object[] args = new Object[paramTypes.length];
            for (int i = 0; i < paramTypes.length; i++) {
                args[i] = resolveDependency(paramTypes[i], def.name());
            }

            Object bean = def.invoke(args);
            if (bean == null) {
                throw new IllegalStateException("Метод @Bean '" + def.name() + "' вернул null");
            }

            if (!def.postProcessor()) {
                for (BeanPostProcessor bpp : postProcessors) {
                    bean = bpp.afterInit(bean, def.name());
                }
            }
            return bean;
        } finally {
            building.removeLast();
        }
    }

    private Object resolveDependency(Class<?> paramType, String consumerName) {
        List<BeanDef> matches = definitions.stream()
                .filter(def -> paramType.isAssignableFrom(def.returnType()))
                .toList();

        if (matches.isEmpty()) {
            throw new IllegalStateException(
                    "Нет бина типа " + paramType.getName() + " для зависимости бина " + consumerName);
        }
        if (matches.size() > 1) {
            String names = matches.stream()
                    .map(BeanDef::name)
                    .collect(Collectors.joining(", "));
            throw new IllegalStateException(
                    "Найдено несколько бинов типа " + paramType.getName() + ": " + names);
        }

        BeanDef dep = matches.getFirst();
        return dep.prototype() ? createPrototype(dep) : getOrCreateSingleton(dep);
    }

    private static Object instantiateConfig(Class<?> configClass) {
        try {
            Constructor<?> ctor = configClass.getDeclaredConstructor();
            ctor.setAccessible(true);
            return ctor.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "Не удалось создать конфиг " + configClass.getName() + " через конструктор без параметров", e);
        }
    }
}
