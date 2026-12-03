package ru.csu.iit.master2026.oot.hw01orderflow.domain;

/**
 * Статус заказа. Паттерн «Состояние»: каждый статус сам знает, куда из него можно перейти.
 *
 * <p>Переходы: NEW → PAID → SHIPPED; NEW и PAID → CANCELLED. Остальное — исключение.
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
        OrderStatus assemble() {
            return ASSEMBLING;
        }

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

    ASSEMBLING {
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

        @Override
        Money refund(Money total) {
            return total.minus(total.percent(5));
        }
    },

    SHIPPED {
        @Override
        public boolean paid() {
            return true;
        }
    },

    CANCELLED;

    OrderStatus pay() {
        throw forbidden("оплатить");
    }

    OrderStatus assemble() {
        throw forbidden("начать сборку");
    }

    OrderStatus ship() {
        throw forbidden("отправить");
    }

    OrderStatus cancel() {
        throw forbidden("отменить");
    }

    public boolean paid() {
        return false;
    }

    Money refund(Money total) {
        return paid() ? total : Money.ZERO;
    }

    private IllegalStateException forbidden(String action) {
        return new IllegalStateException("Нельзя " + action + " заказ в статусе " + this);
    }
}
