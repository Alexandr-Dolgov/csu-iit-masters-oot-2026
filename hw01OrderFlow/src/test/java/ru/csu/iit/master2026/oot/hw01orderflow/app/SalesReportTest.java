package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.SameDayDelivery;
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
    }

    @Test
    void один_скелет_текстовый_формат() {
        assertThat(new TextSalesReport(repository).render()).isEqualTo("""
                ORD-1  PAID      65490.00 руб.
                ORD-2  NEW       650.00 руб.
                Заказов: 2, экспресс: 1, выручка: 65490.00 руб., крупнейший: ORD-1""");
    }

    @Test
    void один_скелет_csv() {
        assertThat(new CsvSalesReport(repository).render()).isEqualTo("""
                id;status;total_kopecks
                ORD-1;PAID;6549000
                ORD-2;NEW;65000
                TOTAL;2;6549000
                """);
    }

    @Test
    void json_отчёт_на_трёх_заказах_и_повторный_вызов() {
        Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                new Email("anna@example.ru"), "+79000000001");
        PlaceOrder placeOrder = new PlaceOrder(repository, new RecordingNotifier());
        Order shipped = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 2, rubles(350))
                .delivery(new Pickup()));
        shipped.pay();
        shipped.ship();

        JsonSalesReport report = new JsonSalesReport(repository);
        String expected = """
                {
                  "orders": [
                    {"id": "ORD-1", "status": "PAID", "totalKopecks": 6549000},
                    {"id": "ORD-2", "status": "NEW", "totalKopecks": 65000},
                    {"id": "ORD-3", "status": "SHIPPED", "totalKopecks": 70000}
                  ],
                  "count": 3,
                  "express": 1,
                  "revenueKopecks": 6619000,
                  "largest": "ORD-1"
                }
                """;

        assertThat(report.render()).isEqualTo(expected);
        assertThat(report.render()).isEqualTo(expected);
    }

    @Test
    void json_отчёт_пустое_хранилище() {
        JsonSalesReport report = new JsonSalesReport(new InMemoryOrderRepository());
        String expected = """
                {
                  "orders": [
                  ],
                  "count": 0,
                  "express": 0,
                  "revenueKopecks": 0,
                  "largest": null
                }
                """;

        assertThat(report.render()).isEqualTo(expected);
        assertThat(report.render()).isEqualTo(expected);
    }

    @Test
    void оба_экспресса_считаются_и_оплаченный_ON_HOLD_входит_в_выручку() {
        InMemoryOrderRepository repo = new InMemoryOrderRepository();
        Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                new Email("anna@example.ru"), "+79000000001");
        PlaceOrder placeOrder = new PlaceOrder(repo, new RecordingNotifier());

        Order sameDayPaidHold = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new SameDayDelivery()));
        sameDayPaidHold.pay();
        sameDayPaidHold.hold();

        Order expressNewHold = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new ExpressDelivery()));
        expressNewHold.hold();

        placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new Pickup()));

        assertThat(new JsonSalesReport(repo).render()).isEqualTo("""
                {
                  "orders": [
                    {"id": "ORD-1", "status": "ON_HOLD", "totalKopecks": 125000},
                    {"id": "ORD-2", "status": "ON_HOLD", "totalKopecks": 85000},
                    {"id": "ORD-3", "status": "NEW", "totalKopecks": 35000}
                  ],
                  "count": 3,
                  "express": 2,
                  "revenueKopecks": 125000,
                  "largest": "ORD-1"
                }
                """);
        assertThat(new TextSalesReport(repo).render()).contains("экспресс: 2, выручка: 1250.00 руб.");
    }
}
