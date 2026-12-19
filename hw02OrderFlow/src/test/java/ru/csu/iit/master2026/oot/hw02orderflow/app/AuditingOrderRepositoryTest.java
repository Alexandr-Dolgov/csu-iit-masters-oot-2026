package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import ru.csu.iit.master2026.oot.hw02orderflow.config.OrderFlowConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryAuditLog;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AuditingOrderRepositoryTest {

    @Test
    void delegatesAllOperationsAndWritesTheirResults() {
        List<String> log = new ArrayList<>();
        var repository = new AuditingOrderRepository(new InMemoryOrderRepository(), TestClocks.DEC_10, log::add);
        OrderId id = repository.nextId();
        Order order = draft().build(id);
        repository.save(order);

        assertThat(repository.find(id)).contains(order);
        assertThat(repository.find(new OrderId("ORD-9"))).isEmpty();
        assertThat(repository.findAll()).containsExactly(order);
        assertThat(log).containsExactly(
                "2026-12-10 10:00:00 nextId ORD-1",
                "2026-12-10 10:00:00 save ORD-1 NEW",
                "2026-12-10 10:00:00 find ORD-1 found",
                "2026-12-10 10:00:00 find ORD-9 missing",
                "2026-12-10 10:00:00 findAll 1");
    }

    @Test
    void recordsFailuresAndRethrowsTheOriginalException() {
        List<String> log = new ArrayList<>();
        OrderRepository inner = mock(OrderRepository.class);
        var repository = new AuditingOrderRepository(inner, TestClocks.DEC_10, log::add);
        OrderId id = new OrderId("ORD-1");
        Order order = draft().build(id);
        var failure = new IllegalStateException("Нет связи");
        when(inner.nextId()).thenThrow(failure);
        doThrow(failure).when(inner).save(order);
        when(inner.find(id)).thenThrow(failure);
        when(inner.findAll()).thenThrow(failure);

        assertThatThrownBy(repository::nextId).isSameAs(failure);
        assertThatThrownBy(() -> repository.save(order)).isSameAs(failure);
        assertThatThrownBy(() -> repository.find(id)).isSameAs(failure);
        assertThatThrownBy(repository::findAll).isSameAs(failure);
        assertThat(log).containsExactly(
                "2026-12-10 10:00:00 nextId failed",
                "2026-12-10 10:00:00 save ORD-1 failed",
                "2026-12-10 10:00:00 find ORD-1 failed",
                "2026-12-10 10:00:00 findAll failed");
    }

    @Test
    void scenariosAndReportsWriteToTheSameSpringAuditLog() {
        try (var context = new AnnotationConfigApplicationContext(
                OrderFlowConfig.class, OrderFlowConfigTest.FixedTime.class)) {
            context.getBean(PlaceOrder.class).place(draft());
            context.getBean(TextSalesReport.class).render();

            assertThat(context.getBean(InMemoryAuditLog.class).lines()).containsExactly(
                    "2027-01-01 00:00:00 nextId ORD-1",
                    "2027-01-01 00:00:00 save ORD-1 NEW",
                    "2027-01-01 00:00:00 findAll 1");
        }
    }

    private static Order.Builder draft() {
        return Order.builder()
                .customer(new Customer(new CustomerId("c-1"), "Анна", new Email("anna@example.ru"), "+79000000001"))
                .item("Чайник", 1, Money.rubles(3190))
                .delivery(new Pickup());
    }
}
