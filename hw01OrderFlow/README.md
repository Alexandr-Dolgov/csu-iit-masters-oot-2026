# hw01OrderFlow. ДЗ1, задачи 1 и 2

Копия конечного состояния `class02OrderFlow` (пакет переименован в `hw01orderflow`).
Условие — в [hw01/README.md](../hw01/README.md), варианты задачи 2 — в [hw01/VARIANTS.md](../hw01/VARIANTS.md).

Вариант 21 включает доставку в день заказа, HTML-отчёт и статус `ON_HOLD`.
У приостановленного заказа `Order.paid()` учитывает, был ли заказ оплачен до приостановки.

## Запуск

```shell
./mvnw -pl hw01OrderFlow test                      # все тесты
docker compose run --rm --build hw01orderflow      # app.Main
```
