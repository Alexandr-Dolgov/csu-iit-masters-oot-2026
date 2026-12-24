package ru.csu.iit.master2026.oot.hw02di;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.*;

/**
 * Свой маленький Spring: контейнер, который читает классы конфигурации с методами {@link Bean}.
 */
public final class MiniContext {

    private static class BeanDefinition {
        private final String name;
        private final Class<?> returnType;
        private final Method method;
        private final Object configInstance;
        private final boolean isPrototype;
        private final boolean isPostProcessor;

        private BeanDefinition(String name, Class<?> returnType, Method method, Object configInstance, boolean isPrototype, boolean isPostProcessor) {
            this.name = name;
            this.returnType = returnType;
            this.method = method;
            this.configInstance = configInstance;
            this.isPrototype = isPrototype;
            this.isPostProcessor = isPostProcessor;
        }
    }

    private final Map<String, BeanDefinition> definitions = new LinkedHashMap<>();
    private final Map<String, Object> singletons = new HashMap<>();
    private final List<BeanPostProcessor> postProcessors = new ArrayList<>();

    public MiniContext(Class<?>... configs) {
        if (configs == null) {
            throw new IllegalArgumentException("Configs cannot be null");
        }

        // 1. Instantiating configuration classes and finding @Bean methods
        List<Object> configInstances = new ArrayList<>();
        for (Class<?> configClass : configs) {
            try {
                var ctor = configClass.getDeclaredConstructor();
                ctor.setAccessible(true);
                Object configObj = ctor.newInstance();
                configInstances.add(configObj);

                for (Method method : configClass.getDeclaredMethods()) {
                    if (method.isAnnotationPresent(Bean.class)) {
                        String name = method.getName();
                        if (definitions.containsKey(name)) {
                            throw new IllegalStateException("Duplicate bean name: " + name);
                        }
                        Class<?> returnType = method.getReturnType();
                        boolean isPrototype = method.isAnnotationPresent(Prototype.class);
                        boolean isPostProcessor = BeanPostProcessor.class.isAssignableFrom(returnType);

                        definitions.put(name, new BeanDefinition(name, returnType, method, configObj, isPrototype, isPostProcessor));
                    }
                }
            } catch (Exception e) {
                if (e instanceof RuntimeException re) {
                    throw re;
                }
                throw new RuntimeException("Failed to instantiate config: " + configClass.getName(), e);
            }
        }

        // 2. Identify BeanPostProcessors first and instantiate them
        // Requirement: "Бины, реализующие BeanPostProcessor, должны создаваться первыми."
        // "Сначала зарегистрировать определения всех бинов, чтобы постпроцессоры могли разрешать зависимости."
        for (BeanDefinition def : definitions.values()) {
            if (def.isPostProcessor) {
                Object beanInstance = createBeanInstance(def, new ArrayDeque<>(), new HashSet<>());
                if (beanInstance instanceof BeanPostProcessor bpp) {
                    postProcessors.add(bpp);
                }
            }
        }

        // 3. Create all Singleton beans
        // "Все Singleton-бинЫ должны быть созданы при создании контекста."
        for (BeanDefinition def : definitions.values()) {
            if (!def.isPrototype && !singletons.containsKey(def.name)) {
                createBeanInstance(def, new ArrayDeque<>(), new HashSet<>());
            }
        }
    }

    private Object createBeanInstance(BeanDefinition def, Deque<String> creationStack, Set<String> visiting) {
        if (visiting.contains(def.name)) {
            // Cycle detected! Construct path e.g. a -> b -> a
            List<String> path = new ArrayList<>(creationStack);
            path.add(def.name);
            String message = String.join(" → ", path);
            throw new IllegalStateException(message);
        }

        if (!def.isPrototype && singletons.containsKey(def.name)) {
            return singletons.get(def.name);
        }

        visiting.add(def.name);
        creationStack.addLast(def.name);

        try {
            Method method = def.method;
            method.setAccessible(true);

            Class<?>[] paramTypes = method.getParameterTypes();
            Object[] args = new Object[paramTypes.length];
            for (int i = 0; i < paramTypes.length; i++) {
                args[i] = resolveDependency(paramTypes[i], creationStack, visiting);
            }

            Object rawBean = method.invoke(def.configInstance, args);

            // Apply BeanPostProcessors
            // "После создания постпроцессоров передавать им каждый следующий создаваемый бин."
            // "Результат afterInit становится объектом, который хранится и возвращается контейнером."
            // "Постпроцессоры не должны бесконечно обрабатывать сами себя."
            Object processedBean = rawBean;
            if (!def.isPostProcessor) {
                for (BeanPostProcessor bpp : postProcessors) {
                    processedBean = bpp.afterInit(processedBean, def.name);
                    if (processedBean == null) {
                        throw new IllegalStateException("BeanPostProcessor " + bpp.getClass().getName() + " returned null for bean " + def.name);
                    }
                }
            }

            if (!def.isPrototype) {
                singletons.put(def.name, processedBean);
            }

            return processedBean;
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException re) {
                throw re;
            }
            throw new RuntimeException(cause);
        } catch (Exception e) {
            if (e instanceof RuntimeException re) {
                throw re;
            }
            throw new RuntimeException(e);
        } finally {
            creationStack.removeLast();
            visiting.remove(def.name);
        }
    }

    private Object resolveDependency(Class<?> paramType, Deque<String> creationStack, Set<String> visiting) {
        List<BeanDefinition> candidates = new ArrayList<>();
        for (BeanDefinition def : definitions.values()) {
            Class<?> beanType = getEffectiveBeanType(def);
            if (paramType.isAssignableFrom(beanType)) {
                candidates.add(def);
            }
        }

        if (candidates.isEmpty()) {
            throw new IllegalStateException("Нет бина типа " + paramType.getName());
        }
        if (candidates.size() > 1) {
            List<String> names = new ArrayList<>();
            for (BeanDefinition c : candidates) {
                names.add(c.name);
            }
            throw new IllegalStateException("Несколько кандидатов для типа " + paramType.getName() + ": " + names);
        }

        BeanDefinition candidate = candidates.get(0);
        // "Если Singleton зависит от Prototype, создать новый Prototype для этого внедрения."
        return createBeanInstance(candidate, creationStack, visiting);
    }

    private Class<?> getEffectiveBeanType(BeanDefinition def) {
        if (!def.isPrototype && singletons.containsKey(def.name)) {
            Object instance = singletons.get(def.name);
            if (instance != null) {
                return instance.getClass();
            }
        }
        return def.returnType;
    }

    /**
     * Бин этого типа или его подтипа. Ни одного — {@link IllegalStateException} с текстом
     * {@code Нет бина типа <Тип>}; больше одного — {@link IllegalStateException}, в тексте имена всех кандидатов.
     */
    public <T> T getBean(Class<T> type) {
        List<BeanDefinition> candidates = new ArrayList<>();
        for (BeanDefinition def : definitions.values()) {
            Class<?> beanType = getEffectiveBeanType(def);
            if (type.isAssignableFrom(beanType)) {
                candidates.add(def);
            }
        }

        if (candidates.isEmpty()) {
            throw new IllegalStateException("Нет бина типа " + type.getName());
        }
        if (candidates.size() > 1) {
            List<String> names = new ArrayList<>();
            for (BeanDefinition c : candidates) {
                names.add(c.name);
            }
            throw new IllegalStateException("Несколько кандидатов для типа " + type.getName() + ": " + names);
        }

        BeanDefinition def = candidates.get(0);
        Object instance = createBeanInstance(def, new ArrayDeque<>(), new HashSet<>());
        return type.cast(instance);
    }
}
