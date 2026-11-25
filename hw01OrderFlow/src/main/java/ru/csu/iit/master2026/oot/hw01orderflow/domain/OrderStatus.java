package ru.csu.iit.master2026.oot.hw01orderflow.domain;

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

        // ДОБАВЛЯЕМ: Из отправленного заказа можно сделать доставленный
        @Override
        OrderStatus deliver() {
            return DELIVERED;
        }
    },

    // ДОБАВЛЯЕМ: Новый статус
    DELIVERED {
        @Override
        public boolean paid() {
            return true; // Заказ доставлен, значит деньги точно получены
        }
    },

    CANCELLED;

    // Базовые методы (запрещают всё, кроме переопределенного)
    OrderStatus pay() {
        throw forbidden("оплатить");
    }

    OrderStatus ship() {
        throw forbidden("отправить");
    }

    OrderStatus cancel() {
        throw forbidden("отменить");
    }

    // ДОБАВЛЯЕМ базовый метод для доставки
    OrderStatus deliver() {
        throw forbidden("доставить");
    }

    public boolean paid() {
        return false;
    }

    private IllegalStateException forbidden(String action) {
        return new IllegalStateException("Нельзя " + action + " заказ в статусе " + this);
    }
}