# class07OrderFlow. Архитектура: OrderFlow

Код к слайдам `slides/class07.md` про OrderFlow. Стартует с конечного состояния `class06OrderFlow`.
История коммитов повторяет демо по шагам: у слайдов внизу хэш коммита, `git checkout <hash>` —
состояние кода для слайда. Драйвер H2 подключён в scope `runtime`: адаптер видит только `java.sql`.

| Пакет | Что это |
|---|---|
| `domain` | `Money`, `Customer`, `Order` с `Order.Builder`, тарифы, `OrderStatus`, `Promo`. У `Order` появился `insured()` — его читает хранилище |
| `app` | Сценарии, отчёты, порты `OrderRepository`, `OrderHistory` и `Notifier`; `Infrastructure`, `CompositeNotifier` |
| `infra` | Адаптеры портов: `InMemoryOrderRepository`, `JdbcOrderRepository` (H2), `ConsoleNotifier`, `RefundNotifier`; семейство `ConsoleInfrastructure` |
| `boot` | Корень композиции `Main`: единственное место, где названы конкретные классы `infra` |
| `vendor.sms` | Условно сторонний клиент SMS-шлюза `SmsGatewayClient` с занятия 3 |

В тестах: `ArchitectureTest` — правило зависимостей на ArchUnit; `infra.OrderRepositoryContract` — общий
контракт порта, его проходят `InMemoryOrderRepositoryTest` и `JdbcOrderRepositoryTest`.

## Тезисы:
* Порты OrderFlow лежат в `app` с занятия 1, адаптеры портов — в `infra`. Правило зависимостей
  нарушал один класс: `app.Main` создавал `ConsoleInfrastructure`. ArchUnit нашёл ровно это место
* Корень композиции знает всех, от него не зависит никто. Перенос `Main` в `boot` сделал правило строгим,
  вывод `Main` не изменился
* `JdbcOrderRepository` — третья реализация порта `OrderRepository`. Сценарии, порты и отчёты при этом
  не изменились — база пришла, как обещало занятие 4
* Заказ из базы собирается тем же `Order.Builder`: инварианты проверяются и при чтении. Статус попадает
  в заказ только через переходы, поэтому адаптер проигрывает их от `NEW` до сохранённого статуса
* Адаптер платит за предметные решения: тариф — класс, в базе — код, новый тариф без кода не сохранится
* Контрактный тест — одни проверки для всех адаптеров порта. Его проходят оба хранилища — значит,
  они подставимы (LSP, занятие 2)
* Фейк в памяти хранит сам объект и прощает забытый `save`. Контракт и тест на базе такое ловят
* ArchUnit пишет через SLF4J; привязки в модуле нет, поэтому в тестах видно предупреждение
  `No SLF4J providers were found` — фасад без адаптера работает как NOP

## Для практики

На занятии у экрана — две задачи:
* **семейство `JdbcInfrastructure`**: третье семейство абстрактной фабрики `Infrastructure` — заказы
  в H2, уведомления как в `ConsoleInfrastructure`. `boot.Main` выбирает семейство по аргументу
  (`--db`), вывод тот же. Что поменялось в `boot`, что в `app`?
* **своё правило ArchUnit**: «`app` не использует `java.sql`» или «адаптеры в `infra` не зовут друг друга».
  Сначала нарушить правило руками и прочитать сообщение ArchUnit, затем вернуть код.

Над чем подумать: где задать URL базы — в адаптере, в семействе или в `boot`? Что будет с заказами
после перезапуска, если убрать `DB_CLOSE_DELAY=-1` или взять файловую базу `jdbc:h2:./orders`?
Как адаптеру сохранить новый тариф, не трогая `domain`?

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
./mvnw -pl class07OrderFlow test                      # все тесты
docker compose run --rm --build class07orderflow      # boot.Main
```
