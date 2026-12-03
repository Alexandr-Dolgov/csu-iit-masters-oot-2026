package ru.csu.iit.master2026.oot.hw01orderflow.domain;

import java.util.Objects;

/**
 * Статус заказа. Паттерн «Состояние»: каждый статус сам знает, куда из него можно перейти.
 *
 * <p>Переходы: NEW → PAID → SHIPPED; NEW и PAID → CANCELLED; NEW и PAID ↔ ON_HOLD → CANCELLED.
 * Остальное — исключение.
 */
public abstract class OrderStatus {

    public static final OrderStatus NEW = new OrderStatus("NEW") {
        @Override
        OrderStatus pay() {
            return PAID;
        }

        @Override
        OrderStatus cancel() {
            return CANCELLED;
        }

        @Override
        OrderStatus hold() {
            return new OnHold(this);
        }
    };

    public static final OrderStatus PAID = new OrderStatus("PAID") {
        @Override
        OrderStatus ship() {
            return SHIPPED;
        }

        @Override
        OrderStatus cancel() {
            return CANCELLED;
        }

        @Override
        OrderStatus hold() {
            return new OnHold(this);
        }

        @Override
        public boolean paid() {
            return true;
        }
    };

    public static final OrderStatus SHIPPED = new OrderStatus("SHIPPED") {
        @Override
        public boolean paid() {
            return true;
        }
    };

    public static final OrderStatus CANCELLED = new OrderStatus("CANCELLED") {
    };

    private final String name;

    private OrderStatus(String name) {
        this.name = name;
    }

    /** Переходы по умолчанию запрещены: статус разрешает только свои. */
    OrderStatus pay() {
        throw forbidden("оплатить");
    }

    OrderStatus ship() {
        throw forbidden("отправить");
    }

    OrderStatus cancel() {
        throw forbidden("отменить");
    }

    OrderStatus hold() {
        throw forbidden("приостановить");
    }

    OrderStatus resume() {
        throw forbidden("возобновить");
    }

    /** Деньги за заказ получены. */
    public boolean paid() {
        return false;
    }

    private IllegalStateException forbidden(String action) {
        return new IllegalStateException("Нельзя " + action + " заказ в статусе " + this);
    }

    @Override
    public String toString() {
        return name;
    }

    private static final class OnHold extends OrderStatus {

        private final OrderStatus previous;

        private OnHold(OrderStatus previous) {
            super("ON_HOLD");
            this.previous = previous;
        }

        @Override
        OrderStatus resume() {
            return previous;
        }

        @Override
        OrderStatus cancel() {
            return CANCELLED;
        }

        @Override
        public boolean paid() {
            return previous.paid();
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof OnHold other && previous.equals(other.previous);
        }

        @Override
        public int hashCode() {
            return Objects.hash("ON_HOLD", previous);
        }
    }
}
