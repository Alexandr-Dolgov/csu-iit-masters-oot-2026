package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.ConsoleNotifier;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ByStatusSalesReportTest {

    @Test
    void rendersByStatus() {
        InMemoryOrderRepository repo = new InMemoryOrderRepository();
        Notifier notifier = new ConsoleNotifier();
        PlaceOrder placeOrder = new PlaceOrder(repo, notifier);

        CustomerId annaId = new CustomerId("CUST-1");
        Customer anna = new Customer(annaId, "Анна", new Email("anna@example.ru"), "79001234567");

        Order paid = placeOrder.place(Order.builder()
                .customer(anna).item("Ноутбук", 1, Money.rubles(64990)).delivery(new ExpressDelivery()));
        paid.pay();

        placeOrder.place(Order.builder()
                .customer(anna).item("Кружка", 1, Money.rubles(350)).delivery(new CourierDelivery()));

        Order shipped = placeOrder.place(Order.builder()
                .customer(anna).item("Кружка", 2, Money.rubles(350)).delivery(new Pickup()));
        shipped.pay();
        shipped.ship();

        ByStatusSalesReport report = new ByStatusSalesReport(repo);
        String result = report.render();

        // Обрати внимание: в конце нет перевода строки, как и у TextSalesReport
        String expected = """
                ORD-1  PAID      65490.00 руб.
                ORD-2  NEW       650.00 руб.
                ORD-3  SHIPPED   700.00 руб.
                PAID: 1, 65490.00 руб.
                NEW: 1, 650.00 руб.
                SHIPPED: 1, 700.00 руб.
                Заказов: 3, экспресс: 1, выручка: 66190.00 руб., крупнейший: ORD-1""";

        assertEquals(expected, result);
    }
}