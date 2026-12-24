package ru.csu.iit.master2026.oot.hw02di;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Свой маленький Spring: контейнер, который читает классы конфигурации с методами {@link Bean}.
 */
public final class MiniContext {

    /** Описание бина: метод конфигурации, его объект, имя, тип, прототип ли. */
    private record BeanDef(Object config, Method method, String name, Class<?> type, boolean prototype) {
    }

    private final Map<String, BeanDef> defs = new LinkedHashMap<>();
    private final Map<String, Object> singletons = new LinkedHashMap<>();
    private final List<BeanPostProcessor> postProcessors = new ArrayList<>();

    public MiniContext(Class<?>... configs) {
        for (Class<?> config : configs) {
            Object instance = newInstance(config);
            for (Method method : config.getDeclaredMethods()) {
                if (method.isAnnotationPresent(Bean.class)) {
                    method.setAccessible(true);
                    String name = method.getName();
                    boolean prototype = method.isAnnotationPresent(Prototype.class);
                    defs.put(name, new BeanDef(instance, method, name, method.getReturnType(), prototype));
                }
            }
        }

        // Постпроцессоры создаются первыми
        for (BeanDef def : new ArrayList<>(defs.values())) {
            if (BeanPostProcessor.class.isAssignableFrom(def.type())) {
                Object processor = create(def, new ArrayList<>());
                postProcessors.add((BeanPostProcessor) processor);
            }
        }

        // Остальные бины создаются в конструкторе
        for (BeanDef def : defs.values()) {
            if (!def.prototype() && !BeanPostProcessor.class.isAssignableFrom(def.type())) {
                singletons.computeIfAbsent(def.name(), k -> create(def, new ArrayList<>()));
            }
        }
    }

    public <T> T getBean(Class<T> type) {
        List<BeanDef> candidates = defs.values().stream()
                .filter(d -> type.isAssignableFrom(d.type()))
                .toList();
        if (candidates.isEmpty()) {
            throw new IllegalStateException("Нет бина типа " + type.getSimpleName());
        }
        if (candidates.size() > 1) {
            throw new IllegalStateException("Несколько бинов типа " + type.getSimpleName() + ": "
                    + candidates.stream().map(BeanDef::name).toList());
        }
        BeanDef def = candidates.get(0);
        Object bean = def.prototype()
                ? create(def, new ArrayList<>())
                : singletons.get(def.name());
        return type.cast(bean);
    }

    /** Создаёт бин: находит зависимости по типу, вызывает метод, применяет постпроцессоры. */
    private Object create(BeanDef def, List<String> path) {
        if (path.contains(def.name())) {
            List<String> cycle = new ArrayList<>(path);
            cycle.add(def.name());
            throw new IllegalStateException(String.join(" → ", cycle));
        }
        path.add(def.name());
        try {
            Parameter[] params = def.method().getParameters();
            Object[] args = new Object[params.length];
            for (int i = 0; i < params.length; i++) {
                args[i] = resolve(params[i].getType(), path);
            }
            Object bean = def.method().invoke(def.config(), args);
            for (BeanPostProcessor processor : postProcessors) {
                bean = processor.afterInit(bean, def.name());
            }
            return bean;
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Ошибка создания бина " + def.name(), e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Нет доступа к методу " + def.name(), e);
        } finally {
            path.remove(path.size() - 1);
        }
    }

    /** Находит зависимость по типу: singleton из кэша или новый прототип. */
    private Object resolve(Class<?> type, List<String> path) {
        List<BeanDef> candidates = defs.values().stream()
                .filter(d -> type.isAssignableFrom(d.type()))
                .toList();
        if (candidates.isEmpty()) {
            throw new IllegalStateException("Нет бина типа " + type.getSimpleName());
        }
        if (candidates.size() > 1) {
            throw new IllegalStateException("Несколько бинов типа " + type.getSimpleName() + ": "
                    + candidates.stream().map(BeanDef::name).toList());
        }
        BeanDef def = candidates.get(0);
        if (def.prototype()) {
            return create(def, path);
        }
        return singletons.computeIfAbsent(def.name(), k -> create(def, path));
    }

    private static Object newInstance(Class<?> type) {
        try {
            var ctor = type.getDeclaredConstructor();
            ctor.setAccessible(true);
            return ctor.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Не удалось создать конфигурацию " + type.getSimpleName(), e);
        }
    }
}