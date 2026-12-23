package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

public class MarkDownSalesReportTest {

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
    }

    @Test
    void три_заказа_таблица_markdown() {
        assertThat(new MarkdownSalesReport(repository).render()).isEqualTo(
                """
                | id | status | total |
                |---|---|---|
                | ORD-1 | PAID | 65490.00 руб. |
                | ORD-2 | NEW | 650.00 руб. |
                | ORD-3 | SHIPPED | 700.00 руб. |
 
                Заказов: 3, экспресс: 1, выручка: 66190.00 руб., крупнейший: ORD-1
                """
        );
    }

    @Test
    void пустое_хранилище() {
        InMemoryOrderRepository repository = new InMemoryOrderRepository();

        assertThat(new MarkdownSalesReport(repository).render()).isEqualTo(
                """
                 | id | status | total |
                 |---|---|---|
 
                 Заказов: 0, экспресс: 0, выручка: 0.00 руб., крупнейший: -
                 """
        );
    }
}
