package ru.csu.iit.master2026.oot.class06base.extension;

import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/**
 * Расширение JUnit: перед каждым тестом подменяет System.out буфером, после — возвращает на место.
 * Тест получает {@link CapturedOutput} параметром метода.
 *
 * <p>JUnit сам зовёт эти методы в нужный момент — тест о них не знает. Состояние между вызовами
 * лежит в {@link ExtensionContext.Store}: расширение одно на все тесты, поэтому полей у него нет.
 */
public class CapturedOutputExtension implements BeforeEachCallback, AfterEachCallback, ParameterResolver {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(CapturedOutputExtension.class);

    @Override
    public void beforeEach(ExtensionContext context) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        store(context).put("original", System.out);
        store(context).put("captured", new CapturedOutput(buffer));
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
    }

    @Override
    public void afterEach(ExtensionContext context) {
        System.setOut(store(context).get("original", PrintStream.class));
    }

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return parameter.getParameter().getType() == CapturedOutput.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameter, ExtensionContext context) {
        return store(context).get("captured", CapturedOutput.class);
    }

    private static ExtensionContext.Store store(ExtensionContext context) {
        return context.getStore(NAMESPACE);
    }
}
