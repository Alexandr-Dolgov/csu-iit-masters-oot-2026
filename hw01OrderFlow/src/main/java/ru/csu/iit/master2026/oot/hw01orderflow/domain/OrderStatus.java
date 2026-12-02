package ru.csu.iit.master2026.oot.hw01orderflow.domain;

/**
 * Статус заказа. Паттерн «Состояние»: каждый статус сам знает, куда из него можно перейти.
 *
 * <p>NEW и PAID допускают приостановку. Возобновление возвращает прежний статус.
 */
public enum OrderStatus {

    NEW {
        @Override
        OrderStatus pay() {
            return PAID;
        }

        @Override
        OrderStatus cancel() {
            return CANCELLED;
        }
    },

    PAID {
        @Override
        OrderStatus ship() {
            return SHIPPED;
        }

        @Override
        OrderStatus cancel() {
            return CANCELLED;
        }

        @Override
        public boolean paid() {
            return true;
        }
    },

    SHIPPED {
        @Override
        public boolean paid() {
            return true;
        }
    },

    CANCELLED,

    ON_HOLD {
        @Override
        OrderStatus cancel() {
            return CANCELLED;
        }
    };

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
        if (this == NEW || this == PAID) {
            return ON_HOLD;
        }
        throw forbidden("приостановить");
    }

    /** {@link Order#paid()} учитывает оплату до приостановки. */
    public boolean paid() {
        return false;
    }

    IllegalStateException forbidden(String action) {
        return new IllegalStateException("Нельзя " + action + " заказ в статусе " + this);
    }
}
