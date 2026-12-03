package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.DeliveryTariff;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.SameDayDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.ConsoleNotifier;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class HomeworkTest {

    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final PlaceOrder placeOrder = new PlaceOrder(orders, new RecordingNotifier());

    @Test
    void sameDayHasFixedPriceAndZeroDays() {
        SameDayDelivery delivery = new SameDayDelivery();
        assertThat(delivery.cost(Money.ZERO)).isEqualTo(rubles(900));
        assertThat(delivery.cost(rubles(100_000))).isEqualTo(rubles(900));
        assertThat(delivery.days()).isZero();
        assertThat(delivery.isExpress()).isTrue();
    }

    @Test
    void sameDayNotificationMatchesExample() {
        Order order = place(new SameDayDelivery(), 350);
        assertThat(notification(order)).isEqualTo(
                "[EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 1250.00 руб. "
                        + "Экспресс-доставка: привезём сегодня." + System.lineSeparator());
    }

    @Test
    void nextDayNotificationKeepsPromise() {
        assertThat(notification(place(new ExpressDelivery(), 350)))
                .endsWith("Экспресс-доставка: привезём завтра." + System.lineSeparator());
    }

    @Test
    void ordinaryDeliveryAndPickupHaveNoPromise() {
        assertThat(notification(place(new CourierDelivery(), 350)))
                .endsWith("Сумма: 650.00 руб." + System.lineSeparator());
        assertThat(notification(place(new Pickup(), 350)))
                .endsWith("Сумма: 350.00 руб." + System.lineSeparator());
    }

    @Test
    void expressCountingUsesTariffContractInsteadOfDaysOrType() {
        place(new ExpressDelivery(), 350);
        place(new SameDayDelivery(), 350);
        place(new Pickup(), 350);
        place(new CourierDelivery(), 350);
        place(new DeliveryTariff() {
            @Override
            public Money cost(Money goods) {
                return Money.ZERO;
            }

            @Override
            public int days() {
                return 2;
            }

            @Override
            public boolean isExpress() {
                return true;
            }
        }, 350);
        assertThat(new TextSalesReport(orders).render()).contains("Заказов: 5, экспресс: 3");
        assertThat(new YamlSalesReport(orders).render()).contains("express: 3\n");
    }

    @Test
    void yamlMatchesVariantExampleAndCanRenderRepeatedly() {
        Order paid = place(new ExpressDelivery(), 64990);
        paid.pay();
        place(new CourierDelivery(), 350);
        Order shipped = placeOrder.place(Order.builder().customer(anna)
                .item("Кружка", 2, rubles(350)).delivery(new Pickup()));
        shipped.pay();
        shipped.ship();
        YamlSalesReport report = new YamlSalesReport(orders);
        String expected = """
                orders:
                  - id: ORD-1
                    status: PAID
                    totalKopecks: 6549000
                  - id: ORD-2
                    status: NEW
                    totalKopecks: 65000
                  - id: ORD-3
                    status: SHIPPED
                    totalKopecks: 70000
                count: 3
                express: 1
                revenueKopecks: 6619000
                largest: ORD-1
                """;
        assertThat(report.render()).isEqualTo(expected);
        assertThat(report.render()).isEqualTo(expected);
    }

    @Test
    void emptyYamlMatchesVariantAndDoesNotKeepState() {
        YamlSalesReport report = new YamlSalesReport(orders);
        String expected = """
                orders: []
                count: 0
                express: 0
                revenueKopecks: 0
                largest: null
                """;
        assertThat(report.render()).isEqualTo(expected);
        assertThat(report.render()).isEqualTo(expected);
        place(new SameDayDelivery(), 350);
        assertThat(report.render()).startsWith("orders:\n  - id: ORD-1\n")
                .contains("count: 1\nexpress: 1\nrevenueKopecks: 0\n")
                .endsWith("largest: ORD-1\n");
    }

    @Test
    void deliveredIsPaidAndIncludedInEveryReport() {
        Order order = place(new SameDayDelivery(), 350);
        order.pay();
        order.ship();
        order.deliver();
        assertThat(String.valueOf(order.status())).isEqualTo("DELIVERED");
        assertThat(order.status().paid()).isTrue();
        assertThat(new YamlSalesReport(orders).render()).isEqualTo("""
                orders:
                  - id: ORD-1
                    status: DELIVERED
                    totalKopecks: 125000
                count: 1
                express: 1
                revenueKopecks: 125000
                largest: ORD-1
                """);
        assertThat(new TextSalesReport(orders).render()).contains("выручка: 1250.00 руб.");
        assertThat(new CsvSalesReport(orders).render()).contains("TOTAL;1;125000\n");
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = "SHIPPED", mode = EnumSource.Mode.EXCLUDE)
    void deliveryFromOtherStatusesIsForbiddenAndKeepsStatus(OrderStatus status) {
        Order order = orderAt(status);
        assertThatThrownBy(order::deliver).isInstanceOf(IllegalStateException.class);
        assertThat(order.status()).isEqualTo(status);
    }

    @Test
    void deliveredIsTerminal() {
        Order order = orderAt(OrderStatus.DELIVERED);
        assertThatThrownBy(order::pay).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(order::ship).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(order::cancel).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(order::deliver).isInstanceOf(IllegalStateException.class);
        assertThat(order.status()).isEqualTo(OrderStatus.DELIVERED);
    }

    private Order orderAt(OrderStatus status) {
        Order order = place(new Pickup(), 350);
        switch (status) {
            case NEW -> { }
            case PAID -> order.pay();
            case SHIPPED -> {
                order.pay();
                order.ship();
            }
            case DELIVERED -> {
                order.pay();
                order.ship();
                order.deliver();
            }
            case CANCELLED -> order.cancel();
        }
        return order;
    }

    private Order place(DeliveryTariff delivery, long price) {
        return placeOrder.place(Order.builder().customer(anna).item("Товар", 1, rubles(price))
                .delivery(delivery));
    }

    private String notification(Order order) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setOut(output);
            new ConsoleNotifier().orderPlaced(order);
        } finally {
            System.setOut(original);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
