package ru.csu.iit.master2026.oot.class07orderflow.boot;

import ru.csu.iit.master2026.oot.class07orderflow.app.CsvSalesReport;
import ru.csu.iit.master2026.oot.class07orderflow.app.Infrastructure;
import ru.csu.iit.master2026.oot.class07orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.class07orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.class07orderflow.app.SalesReport;
import ru.csu.iit.master2026.oot.class07orderflow.app.ShipOrder;
import ru.csu.iit.master2026.oot.class07orderflow.app.TextSalesReport;
import ru.csu.iit.master2026.oot.class07orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.class07orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Email;
import ru.csu.iit.master2026.oot.class07orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Money;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Order;
import ru.csu.iit.master2026.oot.class07orderflow.domain.OrderItem;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Promo;
import ru.csu.iit.master2026.oot.class07orderflow.infra.ConsoleInfrastructure;

import java.time.Clock;
import java.util.List;

import static ru.csu.iit.master2026.oot.class07orderflow.domain.Money.rubles;

/**
 * Корень композиции: здесь, и только здесь, собирается приложение. Пакет boot знает всех —
 * app, infra, domain, — а от него не зависит никто. Поэтому стрелки app → infra больше нет.
 */
public class Main {

    public static void main(String[] args) {
        // Единственное место, где названо конкретное семейство
        Infrastructure infra = new ConsoleInfrastructure();
        PlaceOrder placeOrder = new PlaceOrder(infra.orders(), infra.notifier(), Clock.systemDefaultZone());
        PayOrder payOrder = new PayOrder(infra.orders(), infra.notifier());
        ShipOrder shipOrder = new ShipOrder(infra.orders(), infra.notifier());
        SalesReport report = new TextSalesReport(infra.orders());
        SalesReport csv = new CsvSalesReport(infra.orders());

        Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                new Email("anna@example.ru"), "+79000000001");
        Customer boris = new Customer(new CustomerId("c-2"), "Борис",
                new Email("boris@example.ru"), "+79000000002");
        Customer vera = new Customer(new CustomerId("c-3"), "Вера",
                new Email("vera@example.ru"), "+79000000003");
        List<OrderItem> kettleAndMugs = List.of(
                new OrderItem("Чайник", 1, rubles(2490)),
                new OrderItem("Кружка", 2, rubles(350)));

        Order first = placeOrder.place(Order.builder()
                .customer(anna)
                .items(kettleAndMugs)
                .delivery(new CourierDelivery()));
        payOrder.pay(first.id(), rubles(3490));
        shipOrder.ship(first.id());

        // Тот же заказ со страховкой: 3490 + 3% = 3594.70 — клиент платит ровно столько
        Order second = placeOrder.place(Order.builder()
                .customer(boris)
                .items(kettleAndMugs)
                .delivery(new CourierDelivery())
                .insured());
        payOrder.pay(second.id(), new Money(359_470));

        Order third = placeOrder.place(Order.builder()
                .customer(vera)
                .item("Ноутбук", 1, rubles(64990))
                .delivery(new ExpressDelivery())
                .promo(Promo.SAVE10));
        payOrder.pay(third.id(), rubles(58991));
        shipOrder.ship(third.id());

        // Новое требование логистики: самовывоз, бесплатно, в день заказа
        placeOrder.place(Order.builder()
                .customer(anna)
                .items(kettleAndMugs)
                .delivery(new Pickup()));

        System.out.println(report.render());
        System.out.println();
        System.out.print(csv.render());
    }
}
