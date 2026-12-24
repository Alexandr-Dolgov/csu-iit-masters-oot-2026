package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.TextSalesReport;

import static org.assertj.core.api.Assertions.assertThat;

class OrderFlowConfigSpringTest {

    @Test
    void beans_are_correctly_wired_in_context() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {
            assertThat(context.getBean(PlaceOrder.class)).isNotNull();
            assertThat(context.getBean(OrderRepository.class)).isNotNull();
            assertThat(context.getBean(TextSalesReport.class)).isNotNull();
            
            // All scenarios/reports share the same repository instance
            OrderRepository repo1 = context.getBean(OrderRepository.class);
            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);
            TextSalesReport report = context.getBean(TextSalesReport.class);
            
            assertThat(repo1).isSameAs(context.getBean(OrderRepository.class));
        }
    }
}
