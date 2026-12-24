package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class SalesReportTest {

    private final InMemoryOrderRepository repository = new InMemoryOrderRepository();

    @BeforeEach
    void twoOrders() {
        Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                new Email("anna@example.ru"), "+79000000001");
        PlaceOrder placeOrder = new PlaceOrder(repository, new RecordingNotifier());

        Order paid = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Ноутбук", 1, rubles(64990))
                .delivery(new ExpressDelivery()));
        paid.pay();

        placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery()));

        Order shipped = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 2, rubles(350))
                .delivery(new Pickup()));
        shipped.pay();
        shipped.ship();

        placeOrder.place(Order.builder()
                .customer(anna)
                .item("Телевизор", 1, rubles(100000))
                .delivery(new SameDayDelivery()));
    }

    @Test
    void один_скелет_текстовый_формат() {
        assertThat(new TextSalesReport(repository).render()).isEqualTo("""
                ORD-1  PAID      65490.00 руб.
                ORD-2  NEW       650.00 руб.
                ORD-3  SHIPPED   700.00 руб.
                ORD-4  NEW       100900.00 руб.
                Заказов: 4, экспресс: 2, выручка: 66190.00 руб., крупнейший: ORD-4""");
    }

    @Test
    void один_скелет_csv() {
        assertThat(new CsvSalesReport(repository).render()).isEqualTo("""
                id;status;total_kopecks
                ORD-1;PAID;6549000
                ORD-2;NEW;65000
                ORD-3;SHIPPED;70000
                ORD-4;NEW;10090000
                TOTAL;4;6619000
                """);
    }

    // PaidOnlySalesReport
    @Test
    void пустой_скелет_paid_only() {
        assertThat(new PaidOnlySalesReport(new InMemoryOrderRepository()).render()).isEqualTo(
                "Оплаченных заказов: 0, экспресс: 0, выручка: 0.00 руб., крупнейший: —");
    }

    @Test
    void скелет_paid_only() {
        assertThat(new PaidOnlySalesReport(repository).render()).isEqualTo("""
            ORD-1  PAID      65490.00 руб.
            ORD-3  SHIPPED   700.00 руб.
            Оплаченных заказов: 2, экспресс: 1, выручка: 66190.00 руб., крупнейший: ORD-1""");
    }

    @Test
    void повторный_рендер_paid_only() {
        var report = new PaidOnlySalesReport(repository);

        var expected = """
                ORD-1  PAID      65490.00 руб.
                ORD-3  SHIPPED   700.00 руб.
                Оплаченных заказов: 2, экспресс: 1, выручка: 66190.00 руб., крупнейший: ORD-1""";

        assertThat(report.render()).isEqualTo(expected);
        assertThat(report.render()).isEqualTo(expected);
    }

    @Test
    void отмена_оплаченного_заказа_paid_only() {
        var laptop = repository.find(new OrderId("ORD-1")).orElseThrow();
        laptop.cancel();

        var report = new PaidOnlySalesReport(repository);

        assertThat(report.render()).isEqualTo("""
            ORD-3  SHIPPED   700.00 руб.
            Оплаченных заказов: 1, экспресс: 0, выручка: 700.00 руб., крупнейший: ORD-3""");
    }

    @Test
    void сборка_входит_в_отчёт_до_отмены() {
        Order order = repository.find(new OrderId("ORD-2")).orElseThrow();
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, order::assemble);
        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
        order.pay();
        order.assemble();
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, order::assemble);
        assertThat(order.status()).isEqualTo(OrderStatus.ASSEMBLING);

        var report = new PaidOnlySalesReport(repository);
        assertThat(report.render()).contains("ORD-2  ASSEMBLING 650.00 руб.")
                .endsWith("Оплаченных заказов: 3, экспресс: 1, выручка: 66840.00 руб., крупнейший: ORD-1");

        var notifier = new RecordingNotifier();
        new CancelOrder(repository, notifier).cancel(order.id());
        assertThat(notifier.events).containsExactly("cancelled ORD-2 refund 617.50 руб.");
        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(report.render()).doesNotContain("ORD-2");
    }

    @Test
    void со_сборки_можно_отправить() {
        Order order = repository.find(new OrderId("ORD-1")).orElseThrow();
        order.assemble();
        order.ship();
        assertThat(order.status()).isEqualTo(OrderStatus.SHIPPED);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, order::assemble);
        assertThat(order.status()).isEqualTo(OrderStatus.SHIPPED);
    }
}