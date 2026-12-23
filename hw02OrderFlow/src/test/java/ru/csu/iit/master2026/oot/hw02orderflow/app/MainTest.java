package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.config.OrderFlowConfig;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;

/** Эталон: вывод демо снят до перехода на Spring и с тех пор не меняется. */
class MainTest {

    @Configuration
    static class DecemberClock {
        @Bean
        @Primary
        Clock stoppedClock() {
            return TestClocks.DEC_10;
        }
    }

    @Test
    void вывод_демо_прежний() {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, DecemberClock.class)) {
            Main.run(context);
        } finally {
            System.setOut(original);
        }

        assertThat(buffer.toString(StandardCharsets.UTF_8).replace("\r\n", "\n")).isEqualTo("""
                [EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.
                [EMAIL anna@example.ru] Заказ ORD-1 оплачен
                [EMAIL anna@example.ru] Заказ ORD-1 передан в доставку, срок 3 дн.
                [EMAIL boris@example.ru] Борис, заказ ORD-2 принят. Сумма: 3594.70 руб.
                [EMAIL boris@example.ru] Заказ ORD-2 оплачен
                [SMS +79000000003] Вера, заказ ORD-3 принят. Сумма: 58991.00 руб. Экспресс-доставка: привезём завтра.
                [EMAIL vera@example.ru] Заказ ORD-3 оплачен
                [SMS +79000000003] Заказ ORD-3 передан в доставку, срок 1 дн.
                [EMAIL anna@example.ru] Анна, заказ ORD-4 принят. Сумма: 3190.00 руб.
                ORD-1  SHIPPED   3490.00 руб.
                ORD-2  PAID      3594.70 руб.
                ORD-3  SHIPPED   58991.00 руб.
                ORD-4  NEW       3190.00 руб.
                Заказов: 4, экспресс: 1, выручка: 66075.70 руб., крупнейший: ORD-3

                id;status;total_kopecks
                ORD-1;SHIPPED;349000
                ORD-2;PAID;359470
                ORD-3;SHIPPED;5899100
                ORD-4;NEW;319000
                TOTAL;4;6607570
                """);
    }
}
