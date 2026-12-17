package ru.csu.iit.master2026.oot.class07base.hexagonal;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.class07base.hexagonal.adapter.JdbcSalesSource;
import ru.csu.iit.master2026.oot.class07base.hexagonal.adapter.ReportController;
import ru.csu.iit.master2026.oot.class07base.hexagonal.core.Sale;
import ru.csu.iit.master2026.oot.class07base.hexagonal.core.SalesReport;
import ru.csu.iit.master2026.oot.class07base.hexagonal.core.SalesSource;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class HexagonalTest {

    private final List<Sale> sales = List.of(
            new Sale("Анна", 349_000),
            new Sale("Борис", 359_470),
            new Sale("Борис", -100_000));

    @Test
    void правило_о_выручке_проверяется_без_базы_порт_одна_лямбда() {
        SalesReport report = new SalesReport(() -> sales);

        assertThat(report.revenue()).isEqualTo(608_470);
        assertThat(report.bestCustomer()).isEqualTo("Анна");
    }

    @Test
    void ведущий_адаптер_поверх_ядра() {
        ReportController controller = new ReportController(new SalesReport(() -> sales));

        assertThat(controller.render()).isEqualTo("Выручка: 6084.70 руб., лучший клиент: Анна");
    }

    @Test
    void ведомый_адаптер_проверяется_отдельно_с_базой() {
        JdbcSalesSource jdbc = new JdbcSalesSource("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        jdbc.createTable();
        sales.forEach(jdbc::add);

        assertThat(jdbc.all()).containsExactlyElementsOf(sales);
    }

    @Test
    void ядро_не_заметило_смены_хранилища() {
        JdbcSalesSource jdbc = new JdbcSalesSource("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        jdbc.createTable();
        sales.forEach(jdbc::add);
        SalesSource inMemory = () -> sales;

        assertThat(new SalesReport(jdbc).revenue()).isEqualTo(new SalesReport(inMemory).revenue());
    }
}
