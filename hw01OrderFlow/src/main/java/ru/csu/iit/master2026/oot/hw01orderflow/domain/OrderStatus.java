
package ru.csu.iit.master2026.oot.hw01orderflow.domain;

/**
 * Статус заказа.
 *
 * Переходы:
 * NEW -> PAID -> SHIPPED -> RETURNED
 * NEW и PAID -> CANCELLED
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

        @Override
        OrderStatus returnOrder() {
            return RETURNED;
        }
    },

    CANCELLED,

    RETURNED;

    OrderStatus pay() {
        throw forbidden("оплатить");
    }

    OrderStatus ship() {
        throw forbidden("отправить");
    }

    OrderStatus cancel() {
        throw forbidden("отменить");
    }

    OrderStatus returnOrder() {
        throw forbidden("вернуть");
    }

    /**
     * Деньги за заказ получены.
     */
    public boolean paid() {
        return false;
    }

    private IllegalStateException forbidden(String action) {
        return new IllegalStateException(
                "Нельзя " + action + " заказ в статусе " + this
        );
    }
}
