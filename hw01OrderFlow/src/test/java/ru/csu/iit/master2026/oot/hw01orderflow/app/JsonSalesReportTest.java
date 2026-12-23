
package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class JsonSalesReportTest {

    private final InMemoryOrderRepository repository =
            new InMemoryOrderRepository();

    private final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+79000000001"
    );

    @Test
    void json_отчёт_содержит_заказы_и_итоги() {
        Order first = Order.builder()
                .customer(anna)
                .item("Ноутбук", 1, rubles(64990))
                .delivery(new ExpressDelivery())
                .build(repository.nextId());

        first.pay();
        repository.save(first);

        Order second = Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery())
                .build(repository.nextId());

        repository.save(second);

        Order third = Order.builder()
                .customer(anna)
                .item("Товар", 1, rubles(700))
                .delivery(new Pickup())
                .build(repository.nextId());

        third.pay();
        third.ship();
        repository.save(third);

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

        assertThat(new JsonSalesReport(repository).render())
                .isEqualTo(expected);
    }

    @Test
    void пустое_хранилище_возвращает_пустой_json() {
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

        assertThat(new JsonSalesReport(repository).render())
                .isEqualTo(expected);
    }

    @Test
    void повторный_вызов_render_возвращает_одинаковый_результат() {
        Order order = Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery())
                .build(repository.nextId());

        repository.save(order);

        JsonSalesReport report = new JsonSalesReport(repository);

        String first = report.render();
        String second = report.render();

        assertThat(second).isEqualTo(first);
    }

    @Test
    void json_правильно_расставляет_запятые_между_заказами() {
        for (int i = 0; i < 3; i++) {
            Order order = Order.builder()
                    .customer(anna)
                    .item("Товар", 1, rubles(100))
                    .delivery(new CourierDelivery())
                    .build(repository.nextId());

            repository.save(order);
        }

        String json = new JsonSalesReport(repository).render();

        assertThat(json)
                .contains("{\"id\": \"ORD-1\", \"status\": \"NEW\", \"totalKopecks\": 40000},")
                .contains("{\"id\": \"ORD-2\", \"status\": \"NEW\", \"totalKopecks\": 40000},")
                .contains("{\"id\": \"ORD-3\", \"status\": \"NEW\", \"totalKopecks\": 40000}");

        assertThat(json).doesNotContain(
                "{\"id\": \"ORD-3\", \"status\": \"NEW\", \"totalKopecks\": 40000},"
        );
    }
}
