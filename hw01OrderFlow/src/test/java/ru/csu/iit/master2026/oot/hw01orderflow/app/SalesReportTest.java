package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.SameDayDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderId;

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
    void оба_экспресс_тарифа_учитываются_в_отчёте() {
        Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                new Email("anna@example.ru"), "+79000000001");

        PlaceOrder placeOrder = new PlaceOrder(repository, new RecordingNotifier());

        placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new SameDayDelivery()));

        assertThat(new TextSalesReport(repository).render())
                .contains("Заказов: 3, экспресс: 2");
    }

    @Test
    void отчёт_группирует_заказы_по_статусам() {
        assertThat(new ByStatusSalesReport(repository).render())
                .isEqualTo("""
                    ORD-1  PAID      65490.00 руб.
                    ORD-2  NEW       650.00 руб.
                    PAID: 1, 65490.00 руб.
                    NEW: 1, 650.00 руб.
                    Заказов: 2, экспресс: 1, выручка: 65490.00 руб., крупнейший: ORD-1""");
    }

    @Test
    void заказы_одного_статуса_суммируются() {
        Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                new Email("anna@example.ru"), "+79000000001");

        PlaceOrder placeOrder = new PlaceOrder(repository, new RecordingNotifier());

        placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new SameDayDelivery()));

        assertThat(new ByStatusSalesReport(repository).render())
                .contains("PAID: 1, 65490.00 руб.")
                .contains("NEW: 2, 1900.00 руб.")
                .contains("Заказов: 3, экспресс: 2");
    }

    @Test
    void повторное_формирование_отчёта_не_меняет_результат() {
        var report = new ByStatusSalesReport(repository);

        String first = report.render();
        String second = report.render();

        assertThat(second).isEqualTo(first);
    }

    @Test
    void заказ_на_сборке_учитывается_в_выручке() {
        Order order = repository.find(new OrderId("ORD-1"))
                .orElseThrow();

        order.assemble();

        assertThat(new TextSalesReport(repository).render())
                .contains("ASSEMBLING")
                .contains("выручка: 65490.00 руб.");

        assertThat(new ByStatusSalesReport(repository).render())
                .contains("ASSEMBLING: 1, 65490.00 руб.")
                .contains("выручка: 65490.00 руб.");
    }
}
