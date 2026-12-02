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

class XmlSalesReportTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    @Test
    void три_заказа_как_в_варианте() {
        InMemoryOrderRepository repository = new InMemoryOrderRepository();
        PlaceOrder placeOrder = new PlaceOrder(repository, new RecordingNotifier());
        Order paid = placeOrder.place(Order.builder()
                .customer(anna).item("Ноутбук", 1, rubles(64990)).delivery(new ExpressDelivery()));
        paid.pay();
        placeOrder.place(Order.builder()
                .customer(anna).item("Кружка", 1, rubles(350)).delivery(new CourierDelivery()));
        Order shipped = placeOrder.place(Order.builder()
                .customer(anna).item("Кружка", 2, rubles(350)).delivery(new Pickup()));
        shipped.pay();
        shipped.ship();

        XmlSalesReport report = new XmlSalesReport(repository);
        String expected = """
                <?xml version="1.0" encoding="UTF-8"?>
                <report>
                  <order id="ORD-1" status="PAID" totalKopecks="6549000"/>
                  <order id="ORD-2" status="NEW" totalKopecks="65000"/>
                  <order id="ORD-3" status="SHIPPED" totalKopecks="70000"/>
                  <totals count="3" express="1" revenueKopecks="6619000" largest="ORD-1"/>
                </report>
                """;

        assertThat(report.render()).isEqualTo(expected);
        assertThat(report.render()).isEqualTo(expected);
    }

    @Test
    void пустое_хранилище_без_largest() {
        assertThat(new XmlSalesReport(new InMemoryOrderRepository()).render()).isEqualTo("""
                <?xml version="1.0" encoding="UTF-8"?>
                <report>
                  <totals count="0" express="0" revenueKopecks="0"/>
                </report>
                """);
    }

    @Test
    void приостановленный_оплаченный_входит_в_выручку() {
        InMemoryOrderRepository repository = new InMemoryOrderRepository();
        PlaceOrder placeOrder = new PlaceOrder(repository, new RecordingNotifier());
        Order order = placeOrder.place(Order.builder()
                .customer(anna).item("Кружка", 1, rubles(350)).delivery(new CourierDelivery()));
        order.pay();
        order.hold();

        assertThat(new XmlSalesReport(repository).render()).isEqualTo("""
                <?xml version="1.0" encoding="UTF-8"?>
                <report>
                  <order id="ORD-1" status="ON_HOLD" totalKopecks="65000"/>
                  <totals count="1" express="0" revenueKopecks="65000" largest="ORD-1"/>
                </report>
                """);
    }
}
