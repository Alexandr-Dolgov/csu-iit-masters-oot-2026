# class06OrderFlow. Тестируемость: OrderFlow

Код к слайдам `slides/class06.md` про OrderFlow. Стартует с конечного состояния `class04OrderFlow`.
История коммитов повторяет демо по шагам: у слайдов внизу хэш коммита, `git checkout <hash>` —
состояние кода для слайда. Mockito подключён агентом в `maven-surefire-plugin` (`-javaagent`).

| Пакет | Что это |
|---|---|
| `domain` | `Money`, `Customer`, `Order` с `Order.Builder`, тарифы, `OrderStatus`; у `Promo` новый `NEWYEAR15` со сроком действия `validOn(LocalDate)` |
| `app` | Сценарии, отчёты, порты `OrderRepository`, `OrderHistory` и `Notifier`; `PlaceOrder` получает часы `Clock` через конструктор; `Infrastructure`, `CompositeNotifier`, `Main` |
| `infra` | `InMemoryOrderRepository`, `ConsoleNotifier`, `RefundNotifier`, семейство `ConsoleInfrastructure` |
| `vendor.sms` | Условно сторонний клиент SMS-шлюза `SmsGatewayClient` с занятия 3 |

В тестах `app`: `PlaceOrderTest` — самописные двойники (пустышка `DummyNotifier`, заглушка
`FixedIdRepository`, шпион `RecordingNotifier`, фейк `InMemoryOrderRepository`), `PlaceOrderMockitoTest` —
те же проверки на Mockito, `TestClocks` — остановленные часы.

## Тезисы:
* Двойники для `PlaceOrder` уже были: `InMemoryOrderRepository` — фейк, `RecordingNotifier` — шпион.
  Они появились на занятии 1, потому что зависимости пришли через конструктор
* Пустышка нужна, когда тест идёт по пути, где зависимость не нужна: пустой заказ не доходит до уведомления
* Mockito заменяет самописные классы: `when` — заглушка, `verify` — мок
* `LocalDate.now()` внутри сценария — скрытая зависимость от часов: тест зелёный в декабре и красный
  1 января, а истёкший промокод не проверить вовсе
* `Clock` через конструктор — шов: в тесте часы остановлены (`Clock.fixed`), в `Main` — системные
* Новый промокод `Main` не использует: вывод `Main` не изменился

## Для практики

На занятии у экрана — две задачи:
* **двойники**: тест «1 января новогодний промокод отклоняется: заказ не сохранён, клиент не уведомлён».
  Какой двойник взять для `Notifier`, какой для хранилища? Самописные или Mockito?
* **расширение JUnit**: `@FixedClock("2026-12-31T23:59:00+05:00")` на методе теста, и тест получает
  остановленные часы параметром `Clock clock`. Нужен `ParameterResolver`; пример — `CapturedOutputExtension`
  в `class06base`. Затем переписать тесты `PlaceOrderTest` без `TestClocks`.

Над чем подумать: что делать, если `@FixedClock` не указан, а параметр `Clock` есть? Можно ли повесить
аннотацию на класс, чтобы часы были у всех тестов? Где расширению взять значение аннотации?

## Запуск

```text
[EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.
...
Заказов: 4, экспресс: 1, выручка: 66075.70 руб., крупнейший: ORD-3

id;status;total_kopecks
...
TOTAL;4;6607570
```

```shell
./mvnw -pl class06OrderFlow test                      # все тесты
docker compose run --rm --build class06orderflow      # app.Main
```
