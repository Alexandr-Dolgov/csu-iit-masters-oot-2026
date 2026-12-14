package ru.csu.iit.master2026.oot.class06base.handmock;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Самодельный мок на динамическом прокси JDK из занятия 3. Устроен как Mockito, только меньше:
 * прокси перехватывает каждый вызов, запоминает его и отвечает заготовкой или пустым значением.
 *
 * <p>{@code when(users.findByEmail("a"))} работает так: аргумент {@code when} — результат настоящего
 * вызова мока. Мок запомнил этот вызов как последний, и {@code thenReturn} настраивает именно его.
 */
public final class HandMock implements InvocationHandler {

    private record Call(HandMock mock, String key) {
    }

    private static final ThreadLocal<Call> lastCall = new ThreadLocal<>();

    private final Map<String, Object> answers = new HashMap<>();
    private final List<String> calls = new ArrayList<>();

    private HandMock() {
    }

    /** Только для интерфейсов: {@link Proxy} не умеет наследоваться от класса. */
    public static <T> T mock(Class<T> type) {
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(), new Class<?>[]{type}, new HandMock()));
    }

    /** Все вызовы мока по порядку: {@code "findByEmail(anna@example.ru)"}. */
    public static List<String> calls(Object mock) {
        return List.copyOf(((HandMock) Proxy.getInvocationHandler(mock)).calls);
    }

    public static <R> Stubbing<R> when(R ignoredResultOfCall) {
        Call call = lastCall.get();
        call.mock.calls.removeLast();   // настройка — не вызов
        return value -> call.mock.answers.put(call.key, value);
    }

    public interface Stubbing<R> {
        void thenReturn(R value);
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) {
        if (method.getDeclaringClass() == Object.class) {
            return switch (method.getName()) {
                case "equals" -> proxy == args[0];
                case "hashCode" -> System.identityHashCode(proxy);
                default -> "HandMock(" + proxy.getClass().getInterfaces()[0].getSimpleName() + ")";
            };
        }
        String key = method.getName() + "(" + String.join(", ",
                Arrays.stream(args == null ? new Object[0] : args).map(String::valueOf).toList()) + ")";
        calls.add(key);
        lastCall.set(new Call(this, key));
        return answers.containsKey(key) ? answers.get(key) : empty(method.getReturnType());
    }

    private static Object empty(Class<?> type) {
        if (type == Optional.class) return Optional.empty();
        if (type == List.class) return List.of();
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        return null;
    }
}
