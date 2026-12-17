package ru.csu.iit.master2026.oot.class07base.layers;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.class07base.layers.dao.JdbcSalesDao;
import ru.csu.iit.master2026.oot.class07base.layers.service.ReportService;
import ru.csu.iit.master2026.oot.class07base.layers.web.ReportController;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LayersTest {

    @Test
    void правило_о_выручке_проверяется_только_через_базу() {
        JdbcSalesDao dao = new JdbcSalesDao("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        dao.createTable();
        dao.insert("Анна", 349_000);
        dao.insert("Борис", 359_470);
        dao.insert("Борис", -100_000);

        ReportController controller = new ReportController(new ReportService(dao));

        assertThat(controller.render()).isEqualTo("Выручка: 6084.70 руб., лучший клиент: Анна");
    }

    @Test
    void без_базы_сервис_не_работает() {
        ReportService service = new ReportService(new JdbcSalesDao("jdbc:nowhere:sales"));

        assertThatThrownBy(service::revenue)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No suitable driver");
    }
}
