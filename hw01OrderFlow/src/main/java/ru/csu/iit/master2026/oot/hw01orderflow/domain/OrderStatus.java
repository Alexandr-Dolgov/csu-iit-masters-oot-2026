package ru.csu.iit.master2026.oot.hw01orderflow.domain;

/**
 * Статус заказа. Паттерн «Состояние»: каждый статус сам знает, куда из него можно перейти.
 *
 * <p>Переходы: NEW → PAID → SHIPPED, возможна сборка между оплатой и отправкой. До отправки разрешена отмена. Остальное — исключение.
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
        Money cancellationRefund(Money total) {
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

    /** Деньги за заказ получены. */
    public boolean paid() {
        return false;
    }

    OrderStatus assemble() {
        throw forbidden("передать на сборку");
    }

    Money cancellationRefund(Money total) {
        return paid() ? total : Money.ZERO;
    }

    private IllegalStateException forbidden(String action) {
        return new IllegalStateException("Нельзя " + action + " заказ в статусе " + this);
    }
}