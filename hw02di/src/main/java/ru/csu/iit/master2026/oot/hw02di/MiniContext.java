package ru.csu.iit.master2026.oot.hw02di;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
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

    private final Map<String, BeanDef> defs = new LinkedHashMap<>();
    private final Map<String, Object> singletons = new LinkedHashMap<>();
    private final List<BeanPostProcessor> processors = new ArrayList<>();
    private final List<String> creating = new ArrayList<>();

    public MiniContext(Class<?>... configs) {
        for (Class<?> configClass : configs) {
            register(configClass);
        }
        for (BeanDef def : defs.values()) {
            if (def.postProcessor && !def.prototype) {
                getOrCreateSingleton(def);
            }
        }
        for (Object bean : singletons.values()) {
            if (bean instanceof BeanPostProcessor processor) {
                processors.add(processor);
            }
        }
        for (BeanDef def : defs.values()) {
            if (!def.prototype) {
                getOrCreateSingleton(def);
            }
        }
    }

    /**
     * Бин этого типа или его подтипа. Ни одного — {@link IllegalStateException} с текстом
     * {@code Нет бина типа <Тип>}; больше одного — {@link IllegalStateException}, в тексте имена всех кандидатов.
     */
    public <T> T getBean(Class<T> type) {
        BeanDef def = findUnique(type);
        Object bean = def.prototype ? create(def) : getOrCreateSingleton(def);
        if (!type.isInstance(bean)) {
            throw new IllegalStateException("Нет бина типа " + type.getName());
        }
        return type.cast(bean);
    }

    private void register(Class<?> configClass) {
        Object config = newConfig(configClass);
        Method[] methods = configClass.getDeclaredMethods();
        Arrays.sort(methods, Comparator.comparing(Method::getName));
        for (Method method : methods) {
            if (!method.isAnnotationPresent(Bean.class)) {
                continue;
            }
            method.setAccessible(true);
            String name = method.getName();
            if (defs.containsKey(name)) {
                throw new IllegalStateException("Бин с именем " + name + " уже зарегистрирован");
            }
            Class<?> type = method.getReturnType();
            defs.put(name, new BeanDef(
                    name,
                    config,
                    method,
                    type,
                    method.isAnnotationPresent(Prototype.class),
                    BeanPostProcessor.class.isAssignableFrom(type)));
        }
    }

    private BeanDef findUnique(Class<?> type) {
        List<BeanDef> matches = new ArrayList<>();
        for (BeanDef def : defs.values()) {
            if (matches(def, type)) {
                matches.add(def);
            }
        }
        if (matches.isEmpty()) {
            throw new IllegalStateException("Нет бина типа " + type.getName());
        }
        if (matches.size() > 1) {
            List<String> names = matches.stream().map(def -> def.name).toList();
            throw new IllegalStateException("Несколько бинов типа " + type.getName() + ": " + names);
        }
        return matches.getFirst();
    }

    private boolean matches(BeanDef def, Class<?> type) {
        if (!def.prototype && singletons.containsKey(def.name)) {
            return type.isInstance(singletons.get(def.name));
        }
        return type.isAssignableFrom(def.type);
    }

    private Object getOrCreateSingleton(BeanDef def) {
        Object existing = singletons.get(def.name);
        if (existing != null) {
            return existing;
        }
        Object created = create(def);
        singletons.put(def.name, created);
        return created;
    }

    private Object create(BeanDef def) {
        if (creating.contains(def.name)) {
            List<String> path = new ArrayList<>(creating.subList(creating.indexOf(def.name), creating.size()));
            path.add(def.name);
            throw new IllegalStateException(String.join(" → ", path));
        }
        creating.add(def.name);
        try {
            Object bean = invoke(def);
            if (!def.postProcessor) {
                for (BeanPostProcessor processor : processors) {
                    bean = processor.afterInit(bean, def.name);
                }
            }
            return bean;
        } finally {
            creating.remove(creating.size() - 1);
        }
    }

    private Object invoke(BeanDef def) {
        Class<?>[] parameterTypes = def.method.getParameterTypes();
        Object[] args = new Object[parameterTypes.length];
        for (int i = 0; i < parameterTypes.length; i++) {
            args[i] = getBean(parameterTypes[i]);
        }
        try {
            return def.method.invoke(def.config, args);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Не удалось создать бин " + def.name, e);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException("Не удалось создать бин " + def.name, cause);
        }
    }

    private static Object newConfig(Class<?> configClass) {
        try {
            var constructor = configClass.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Не удалось создать конфигурацию " + configClass.getName(), e);
        }
    }

    private record BeanDef(
            String name,
            Object config,
            Method method,
            Class<?> type,
            boolean prototype,
            boolean postProcessor) {
    }
}
