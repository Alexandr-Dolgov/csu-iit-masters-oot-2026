package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.SameDayDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class SameDaySalesReportTest {

    @Test
    void оба_экспресса_считаются() {
        InMemoryOrderRepository repository = new InMemoryOrderRepository();
        Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                new Email("anna@example.ru"), "+79000000001");
        PlaceOrder placeOrder = new PlaceOrder(repository, new RecordingNotifier());
        placeOrder.place(Order.builder()
                .customer(anna)
                .item("Книга", 1, rubles(100))
                .delivery(new ExpressDelivery()));
        placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new SameDayDelivery()));

        assertThat(new TextSalesReport(repository).render()).isEqualTo("""
                ORD-1  NEW       600.00 руб.
                ORD-2  NEW       1250.00 руб.
                Заказов: 2, экспресс: 2, выручка: 0.00 руб., крупнейший: ORD-2""");
    }
}
