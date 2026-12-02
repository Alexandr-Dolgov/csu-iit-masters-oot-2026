
package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class SalesReportTest {

    private final InMemoryOrderRepository repository =
            new InMemoryOrderRepository();

    private final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+79000000001"
    );

    @BeforeEach
    void twoOrders() {
        PlaceOrder placeOrder =
                new PlaceOrder(repository, new RecordingNotifier());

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

    private Order createReturnedOrder(
            InMemoryOrderRepository targetRepository) {

        Order order = Order.builder()
                .customer(anna)
                .item("Ноутбук", 1, rubles(64990))
                .delivery(new CourierDelivery())
                .build(targetRepository.nextId());

        order.pay();
        order.ship();
        order.returnOrder();

        targetRepository.save(order);

        return order;
    }

    @Test
    void возвращённый_заказ_не_входит_в_выручку() {
        InMemoryOrderRepository emptyRepository =
                new InMemoryOrderRepository();

        createReturnedOrder(emptyRepository);

        String report =
                new TextSalesReport(emptyRepository).render();

        assertThat(report)
                .contains("RETURNED")
                .contains("Заказов: 1,")
                .contains("выручка: 0.00 руб.");
    }

    @Test
    void json_отчёт_показывает_returned_и_нулевую_выручку() {
        InMemoryOrderRepository emptyRepository =
                new InMemoryOrderRepository();

        createReturnedOrder(emptyRepository);

        String json =
                new JsonSalesReport(emptyRepository).render();

        assertThat(json).isEqualTo("""
                {
                  "orders": [
                    {"id": "ORD-1", "status": "RETURNED", "totalKopecks": 6499000}
                  ],
                  "count": 1,
                  "express": 0,
                  "revenueKopecks": 0,
                  "largest": "ORD-1"
                }
                """);
    }

    @Test
    void возвращённый_заказ_не_увеличивает_общую_выручку() {
        createReturnedOrder(repository);

        String report = new TextSalesReport(repository).render();

        assertThat(report)
                .contains("ORD-3  RETURNED  64990.00 руб.")
                .contains("Заказов: 3,")
                .contains("выручка: 65490.00 руб.");
    }

    @Test
    void json_возвращённый_заказ_не_увеличивает_общую_выручку() {
        createReturnedOrder(repository);

        String json = new JsonSalesReport(repository).render();

        assertThat(json).isEqualTo("""
                {
                  "orders": [
                    {"id": "ORD-1", "status": "PAID", "totalKopecks": 6549000},
                    {"id": "ORD-2", "status": "NEW", "totalKopecks": 65000},
                    {"id": "ORD-3", "status": "RETURNED", "totalKopecks": 6499000}
                  ],
                  "count": 3,
                  "express": 1,
                  "revenueKopecks": 6549000,
                  "largest": "ORD-1"
                }
                """);
    }
}
