---
theme: default
title: Занятие 7 · Архитектура
info: |
  Занятие 7 курса «Объектно-ориентированные технологии»
  Магистратура ЧелГУ, 1 курс, 1 семестр

  Программы: 09.04.04 «Программная инженерия», 02.04.02 «ФИИТ»
class: text-left
highlighter: shiki
lineNumbers: false
transition: slide-left
slideNumbers: true
exportFilename: ООТ-07
---

# Занятие 7

## Архитектура

<div class="pt-10 text-sm opacity-60">
Объектно-ориентированные технологии
</div>

<div class="text-sm opacity-50">
Магистратура. Институт информационных технологий. ЧелГУ
<br> · 09.04.04 «Программная инженерия»
<br> · 02.04.02 «Фундаментальная информатика и информационные технологии»
</div>

<!--
Код: модули class07base (теория, демо — тесты) и class07OrderFlow (OrderFlow).
Хэш внизу слайда — git checkout <hash>, состояние кода для слайда.
Бюджет: демо ~110 мин (часть 1 — 60, часть 2 — 30, итоги курса — 20), совместные задачи — 60–75 мин.
Если затягивается — сократить слайды «Фасад» и «SOLID и правило зависимостей» до одной фразы.
-->

---
layout: default
---

# План занятия

<div class="grid grid-cols-3 gap-8 mt-6">

<div>

### Часть 1 · правило зависимостей

- слои и куда смотрят стрелки
- порт в ядре, адаптер снаружи
- гексагональная архитектура
- ArchUnit: архитектура как тест
- корень композиции в OrderFlow

</div>

<div>

### Часть 2 · адаптеры порта

- JDBC-адаптер для `OrderRepository`
- восстановление заказа из базы
- контрактный тест
- фасад и SLF4J

</div>

<div>

### Итоги курса

- паттерны курса на OrderFlow
- SOLID и правило зависимостей
- что читать дальше
- совместные задачи

</div>

</div>

---
layout: default
---

# С прошлых занятий

<div class="mt-6 text-lg leading-relaxed">

<div class="mb-5"><span class="accent font-bold">①</span> Занятие 1: сценарии получают <b>порты</b> <code>OrderRepository</code> и <code>Notifier</code> через конструктор.</div>

<div class="mb-5"><span class="accent font-bold">②</span> Занятие 3: <code>Infrastructure</code> — абстрактная фабрика; «окружений станет больше: демо, тесты, <b>база</b>».</div>

<div class="mb-5"><span class="accent font-bold">③</span> Занятие 4: DIP — интерфейс принадлежит клиенту; сценарий <b>не перекомпилируется</b>, когда появится база.</div>

<div class="mb-5"><span class="accent font-bold">④</span> Занятие 6: узкий порт подменяется <b>одной лямбдой</b>, фейк <code>InMemoryOrderRepository</code> есть с занятия 1.</div>

</div>

<div class="callout mt-8">

Сегодня проверим эти обещания: база придёт в OrderFlow, а сценарии останутся прежними. Решения, которые мы принимали по одному классу, вместе образуют **архитектуру** — и её можно проверять тестом.

</div>

---
layout: section
---

# Часть 1

## Правило зависимостей

---
layout: two-cols
commit: "2e36be8"
---

# Слои

```java
// web → service → dao → база
public class ReportController {
    private final ReportService service;
    ...
}

public class ReportService {
    private final JdbcSalesDao dao;   // конкретный DAO

    /** Выручка: возвраты вычитаются. */
    public long revenue() {
        return dao.findAll().stream()
                .mapToLong(SaleRow::kopecks).sum();
    }
}

public class JdbcSalesDao {
    public List<SaleRow> findAll() { /* SELECT ... */ }
}
```

::right::

<div class="pl-8 pt-4">

```java
@Test
void правило_о_выручке_проверяется_только_через_базу() {
    JdbcSalesDao dao = new JdbcSalesDao("jdbc:h2:mem:...");
    dao.createTable();
    dao.insert("Анна", 349_000);
    ...
}

@Test
void без_базы_сервис_не_работает() {
    // jdbc:nowhere → "No suitable driver"
}
```

<div class="callout text-sm mt-4">

Слои упорядочивают вызовы: каждый зовёт только нижний. Но стрелка **зависимости** тоже идёт вниз: правило о выручке знает DAO, его `SaleRow` и, через них, таблицу.

</div>

- тест правила поднимает базу
- смена хранилища правит сервис
- сервис нельзя собрать без JDBC

</div>

---
layout: two-cols
commit: "b3a4627"
---

# Порт в ядре

```java
// hexagonal.core — ядро
public record Sale(String customer, long kopecks) { }

/** Порт: откуда ядру взять продажи.
    Словами ядра — ни таблиц, ни SQL. */
public interface SalesSource {
    List<Sale> all();
}

public class SalesReport {
    private final SalesSource sales;
    public long revenue() { ... }      // те же правила
    public String bestCustomer() { ... }
}

// hexagonal.adapter — снаружи
public class JdbcSalesSource implements SalesSource { ... }
public class ReportController { ... }  // зовёт SalesReport
```

::right::

<div class="pl-8 pt-4">

```java
@Test
void правило_о_выручке_проверяется_без_базы_...() {
    SalesReport report = new SalesReport(() -> sales);

    assertThat(report.revenue()).isEqualTo(608_470);
    assertThat(report.bestCustomer()).isEqualTo("Анна");
}

@Test
void ведомый_адаптер_проверяется_отдельно_с_базой() { ... }
```

```text
layers:     service ──► dao ──► java.sql
hexagonal:  core ◄── adapter ──► java.sql
```

<div class="callout text-sm mt-3">

Код тот же, стрелка развёрнута: `JdbcSalesSource` зависит от ядра — реализует его порт и строит его `Sale`. Это DIP из занятия 4 на уровне пакетов.

</div>

</div>

---
layout: default
---

# Гексагональная архитектура

```text
  ведущие адаптеры            ядро                         ведомые адаптеры
                    ┌───────────────────────────────┐
  boot.Main ──────► │  PlaceOrder, PayOrder, …      │
  тесты ──────────► │        │             │        │
  (HTTP, CLI) ────► │        ▼             ▼        │
                    │  OrderRepository   Notifier   │ ◄──── InMemoryOrderRepository
                    │     (порт)          (порт)    │ ◄──── JdbcOrderRepository
                    │                               │ ◄──── ConsoleNotifier, SmsNotifier
                    │  domain: Order, Money, …      │
                    └───────────────────────────────┘
```

<div class="grid grid-cols-3 gap-6 mt-4 text-sm">

<div>

**Ведущий адаптер** зовёт ядро: `Main`, контроллер, тест. Ядро не знает, кто его вызвал.

</div>

<div>

**Порт** — интерфейс ядра на языке ядра. Принадлежит приложению.

</div>

<div>

**Ведомый адаптер порта** реализует порт для технологии: база, почта, SMS.

</div>

</div>

<div class="text-sm opacity-60 mt-3">
Шесть граней шестиугольника ничего не значат: Кокберн рисовал его, чтобы портов хватило места. Синонимы — «порты и адаптеры».
</div>

---
layout: default
---

# Из литературы: порты и адаптеры

<div class="quote">

> *Allow an application to equally be driven by users, programs, automated test or batch scripts, and to be developed and tested in isolation from its eventual run-time devices and databases.*

Пусть приложением одинаково управляют пользователи, программы, автоматические тесты и пакетные скрипты, и пусть его разрабатывают и тестируют в изоляции от устройств и баз данных, с которыми оно в итоге будет работать. <span class="opacity-50 text-xs">(пер. наш)</span>

<div class="quote-src">Cockburn A. Hexagonal Architecture. — alistair.cockburn.us, 2005</div>

</div>

<div class="quote mt-4">

> *Source code dependencies must point only inward, toward higher-level policies.*

Зависимости в исходном коде должны быть направлены только внутрь, к политикам более высокого уровня. <span class="opacity-50 text-xs">(пер. наш)</span>

<div class="quote-src">Martin R. C. Clean Architecture. — Prentice Hall, 2017. ISBN 978-0-13-449416-6. Ch. 22 «The Clean Architecture», «The Dependency Rule»</div>

</div>

<div class="text-sm opacity-70 mt-2">
Луковая архитектура (Палермо), чистая архитектура (Мартин), порты и адаптеры (Кокберн) — разные картинки одного <b>правила зависимостей</b>.
</div>

---
layout: two-cols
---

# OrderFlow на карте

```text
domain   Order, Money, OrderStatus, Promo, тарифы
           ▲
app      PlaceOrder, PayOrder, ShipOrder, CancelOrder
         порты: OrderRepository, OrderHistory, Notifier
         Infrastructure, CompositeNotifier
           ▲
infra    InMemoryOrderRepository, ConsoleNotifier, …
         ConsoleInfrastructure
           │
           ▼
vendor   SmsGatewayClient   (условно чужой код)
```

::right::

<div class="pl-8 pt-4">

Где здесь ядро, где порты, где адаптеры?

- `domain` + `app` — ядро
- порты лежат в `app` с занятия 1
- `infra` — ведомые адаптеры портов
- `vendor.sms` — чужая библиотека, её видит только адаптер

<div class="callout text-sm mt-6">

Вопрос аудитории: где лежит `Main`, кто его ведущий адаптер — и не нарушает ли он правило зависимостей?

</div>

</div>

<!--
Main лежит в app и создаёт ConsoleInfrastructure — стрелка app → infra. Это и поймает ArchUnit на следующих слайдах.
-->

---
layout: two-cols
commit: "1af2e95"
---

# ArchUnit

```java
JavaClasses classes = new ClassFileImporter()
        .withImportOption(DO_NOT_INCLUDE_TESTS)
        .importPackages("...class07base");

/** Правило зависимостей: правила отчёта не знают
    ни внешнего пакета, ни JDBC. */
ArchRule rulesKnowNothingOutside(String rules, String outside) {
    return noClasses().that().resideInAPackage(rules)
            .should().dependOnClassesThat()
            .resideInAnyPackage(outside, "java.sql..");
}

rulesKnowNothingOutside("..hexagonal.core..",
                        "..hexagonal.adapter..")
        .check(classes);                     // держится

rulesKnowNothingOutside("..layers.service..",
                        "..layers.dao..")
        .evaluate(classes).hasViolation();   // true
```

::right::

<div class="pl-8 pt-2">

```text
Rule 'no classes that reside in a package
'..layers.service..' should depend on classes that
reside in any package ['..layers.dao..', 'java.sql..']'
was violated (7 times):
Field <...ReportService.dao> has type
  <...layers.dao.JdbcSalesDao> in (ReportService.java:0)
Method <...ReportService.revenue()> calls method
  <...JdbcSalesDao.findAll()> in (ReportService.java:24)
...
```

```java
layeredArchitecture().consideringOnlyDependenciesInLayers()
    .layer("Web").definedBy("..layers.web..")
    .layer("Service").definedBy("..layers.service..")
    .layer("Dao").definedBy("..layers.dao..")
    .whereLayer("Web").mayNotBeAccessedByAnyLayer()
    .whereLayer("Service").mayOnlyBeAccessedByLayers("Web")
    .whereLayer("Dao").mayOnlyBeAccessedByLayers("Service")
    .check(classes);                  // держится!
```

<div class="callout text-sm mt-2">

Слои соблюдены, правило зависимостей нарушено. ArchUnit читает **байт-код** и проверяет каждое правило отдельно.

</div>

</div>

---
layout: two-cols
commit: "179e9f7"
---

# ArchUnit на OrderFlow

```java
@Test
void domain_ни_от_кого_не_зависит() {
    noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("..app..", "..infra..",
                                "..vendor..")
            .check(classes);
}

@Test
void app_не_зависит_от_infra_нарушение_одно_main() {
    EvaluationResult result = noClasses()
            .that().resideInAPackage("..app..")
            .should().dependOnClassesThat()
            .resideInAPackage("..infra..")
            .evaluate(classes);

    assertThat(result.getFailureReport().getDetails())
            .isNotEmpty()
            .allMatch(line -> line.startsWith(
                "Method <...class07orderflow.app.Main.main("));
}
```

::right::

<div class="pl-8 pt-8">

```text
was violated (1 times):
Method <...app.Main.main([Ljava.lang.String;)>
  calls constructor
  <...infra.ConsoleInfrastructure.<init>()>
  in (Main.java:25)
```

<div class="callout text-sm mt-4">

`domain` чист с занятия 1. В `app` нарушение одно — `Main`: он создаёт `ConsoleInfrastructure`. Остальные сценарии видят только порты.

</div>

<div class="text-sm opacity-60 mt-4">
Тест фиксирует нарушение и остаётся зелёным — так сборка не ломается между шагами демо. В проекте правило сразу пишут через <code>check</code>.
</div>

</div>

---
layout: two-cols
commit: "2ca6059"
---

# Корень композиции

```java
package ru.csu.iit.master2026.oot.class07orderflow.boot;

/** Корень композиции: boot знает всех,
    от него не зависит никто. */
public class Main {
    public static void main(String[] args) {
        Infrastructure infra = new ConsoleInfrastructure();
        PlaceOrder placeOrder = new PlaceOrder(infra.orders(),
                infra.notifier(), Clock.systemDefaultZone());
        ...
    }
}
```

```java
noClasses().that().resideInAPackage("..app..")
    .should().dependOnClassesThat()
    .resideInAnyPackage("..infra..", "..vendor..", "..boot..")
    .check(classes);                       // строго

classes().that().resideInAPackage("..vendor..")
    .should().onlyHaveDependentClassesThat()
    .resideInAnyPackage("..vendor..", "..infra..")
    .check(classes);
```

::right::

<div class="pl-8 pt-4">

<div class="quote">

> *A Composition Root is a (preferably) unique location in an application where modules are composed together.*

Корень композиции — (желательно) единственное место в приложении, где модули собираются вместе. <span class="opacity-50 text-xs">(пер. наш)</span>

<div class="quote-src">Seemann M. Dependency Injection in .NET. — Manning, 2011. ISBN 978-1-935182-50-4</div>

</div>

<div class="callout text-sm">

`Main` переехал в `boot` — и стрелки `app → infra` больше нет. Вывод `Main` прежний, в `docker-compose.yml` новый `MAIN_CLASS`.

</div>

<div class="text-sm opacity-60 mt-3">
Spring-контекст из занятия 4 — тот же корень композиции: конфигурация знает всех, сценарии не знают о ней.
</div>

</div>

---
layout: default
---

# Итоги части 1

<div class="mt-6 text-lg leading-relaxed">

<div class="mb-5"><span class="accent font-bold">①</span> Слои упорядочивают вызовы. Правило зависимостей задаёт, куда смотрят стрелки <b>в исходном коде</b>: внутрь, к домену.</div>

<div class="mb-5"><span class="accent font-bold">②</span> Порт — интерфейс ядра на его языке. Адаптер порта реализует его снаружи; ведущий адаптер зовёт ядро.</div>

<div class="mb-5"><span class="accent font-bold">③</span> ArchUnit превращает архитектурное правило в тест: нарушение видно в сборке, до код-ревью.</div>

<div class="mb-5"><span class="accent font-bold">④</span> Корень композиции знает всех, от него не зависит никто. В OrderFlow это <code>boot.Main</code>.</div>

</div>

---
layout: section
---

# Часть 2

## Адаптеры порта

---
layout: two-cols
commit: "c4e5a7c"
---

# JDBC-адаптер

```java
/** Адаптер порта для реляционной базы. Знает только
    JDBC: драйвер приходит с classpath по URL. */
public final class JdbcOrderRepository
        implements OrderRepository {

    public JdbcOrderRepository(String url) { ... }

    public OrderId nextId() {
        // SELECT NEXT VALUE FOR order_seq → "ORD-" + n
    }

    /** После создания у заказа меняется только статус. */
    public void save(Order order) {
        // UPDATE orders SET status = ? WHERE id = ?
        // 0 строк → INSERT orders + INSERT order_items
    }
    public Optional<Order> find(OrderId id) { ... }
    public List<Order> findAll() { ... ORDER BY row_no }
}
```

```xml
<artifactId>h2</artifactId>
<scope>runtime</scope>   <!-- код H2 не видит -->
```

::right::

<div class="pl-8 pt-2">

```text
orders                       order_items
─────────────────────        ──────────────────
row_no  (identity)           order_id → orders
id      ORD-3                line     1
customer_id, _name,          sku      Ноутбук
  _email, _phone             quantity 1
delivery  EXPRESS            price_kopecks
promo     SAVE10                      6499000
insured   TRUE
status    SHIPPED
```

```java
/** Тариф — класс без полей, в базе — код. */
Map<DeliveryTariff, String> TARIFF_CODES = Map.of(
        new CourierDelivery(), "COURIER",
        new ExpressDelivery(), "EXPRESS",
        new Pickup(), "PICKUP");
```

<div class="callout text-sm mt-2">

Сценарии, порты и отчёты не изменились. В `domain` — одна строка: `Order.insured()`, адаптеру нужно прочитать всё, что он сохраняет.

</div>

</div>

---
layout: two-cols
commit: "c4e5a7c"
---

# Заказ из базы

```java
Order restore(ResultSet row, List<OrderItem> items) {
    Order.Builder draft = Order.builder()
            .customer(new Customer(...))
            .items(items)
            .delivery(TARIFFS.get(row.getString("delivery")))
            .promo(Promo.valueOf(row.getString("promo")));
    if (row.getBoolean("insured")) {
        draft.insured();
    }
    Order order = draft.build(new OrderId(row.getString("id")));
    replay(order, OrderStatus.valueOf(row.getString("status")));
    return order;
}

/** В базе — итог, путь к нему проигрываем от NEW. */
void replay(Order order, OrderStatus status) {
    switch (status) {
        case NEW -> { }
        case PAID -> order.pay();
        case SHIPPED -> { order.pay(); order.ship(); }
        case CANCELLED -> order.cancel();
    }
}
```

::right::

<div class="pl-8 pt-6">

Статус в `Order` меняется только переходами — его охраняет «Состояние» (занятие 2). Как адаптеру собрать заказ в статусе `SHIPPED`?

| Способ | Цена |
|---|---|
| проиграть переходы | домен не меняется; адаптер знает путь к статусу |
| `Order.restore(..., status)` | проще адаптеру; любой код может обойти переходы |
| рефлексия в поле `status` | ломается при переименовании; так делают ORM |

<div class="callout text-sm mt-4">

Мы выбрали первый: инвариант дороже удобства адаптера. Заказ из базы проходит через тот же `Builder` — пустой заказ из базы тоже не соберётся.

</div>

</div>

<!--
Отменённый после оплаты заказ восстановится как отменённый из NEW: история переходов в базе не хранится, paid() у обоих false.
Тест: отменённый_оплаченный_заказ_восстановлен_без_оплаты.
-->

---
layout: two-cols
commit: "dca0ae2"
---

# Контрактный тест

```java
abstract class OrderRepositoryContract {
    protected abstract OrderRepository emptyRepository();
    @Test void идентификаторы_по_порядку_с_первого()
    @Test void сохранённый_заказ_находится_с_той_же_суммой()
    @Test void новый_статус_виден_после_save()
    @Test void неизвестный_заказ_не_найден()
    @Test void все_заказы_в_порядке_сохранения()
}

class InMemoryOrderRepositoryTest
        extends OrderRepositoryContract {
    protected OrderRepository emptyRepository() {
        return new InMemoryOrderRepository(); }
}

class JdbcOrderRepositoryTest
        extends OrderRepositoryContract {
    protected OrderRepository emptyRepository() {
        return new JdbcOrderRepository("jdbc:h2:mem:"
                + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    }
}
```

::right::

<div class="pl-8 pt-4">

<div class="callout text-sm">

Оба адаптера проходят контракт — значит, они **подставимы**: принцип подстановки из занятия 2, проверенный тестом.

</div>

```java
// InMemoryOrderRepositoryTest
@Test
void фейк_снисходительнее_изменение_видно_и_без_save() {
    orders.save(order);
    order.pay();          // save забыли
    assertThat(orders.find(order.id()).orElseThrow()
            .status()).isEqualTo(PAID);
}

// JdbcOrderRepositoryTest
@Test
void без_save_изменение_в_базу_не_попадает() {
    ... .isEqualTo(NEW);
}
```

<div class="text-sm opacity-70 mt-2">
Фейк хранит сам объект и прощает забытый <code>save</code>. Сценарий с такой ошибкой на фейке зелёный, на базе — нет. Контракт описывает, что обещает порт; поведение сверх него — случайность реализации.
</div>

</div>

---
layout: default
---

# Из литературы: хранилище

<div class="quote">

> *Mediates between the domain and data mapping layers using a collection-like interface for accessing domain objects.*

Посредничает между доменом и слоем отображения данных, давая доступ к доменным объектам через интерфейс, похожий на коллекцию. <span class="opacity-50 text-xs">(пер. наш)</span>

<div class="quote-src">Fowler M. Patterns of Enterprise Application Architecture. — Addison-Wesley, 2002. ISBN 0-321-12742-0. «Repository»</div>

</div>

<div class="grid grid-cols-2 gap-10 mt-6">

<div class="text-sm">

**В OrderFlow**

- `OrderRepository` — хранилище: `save`, `find`, `findAll`, как у коллекции
- `JdbcOrderRepository` — хранилище и отображение данных (Data Mapper) в одном классе
- ORM (Hibernate, Spring Data) делают отображение по аннотациям и рефлексии

</div>

<div class="callout text-sm">

Отображатель данных по Фаулеру держит объекты и базу **независимыми друг от друга**. У нас `Order` не знает про таблицы — правило зависимостей в действии.

</div>

</div>

---
layout: two-cols
commit: "0a4f505"
---

# Фасад

```java
/** Паттерн «Фасад»: одна точка входа вместо поиска,
    выбора и настройки реализации. */
public final class Logs {

    private static final LogProvider PROVIDER = choose(
            ServiceLoader.load(LogProvider.class).stream()
                    .map(ServiceLoader.Provider::get).toList(),
            System.err);

    public static Log get(Class<?> type) {
        return PROVIDER.logger(type.getName());
    }

    /** Нет провайдера — NOP; несколько — первый. */
    static LogProvider choose(List<LogProvider> found,
                              PrintStream warnings) { ... }
}

public class Checkout {
    private static final Log log = Logs.get(Checkout.class);
    ...
}
```

::right::

<div class="pl-8 pt-2">

```text
src/test/resources/META-INF/services/
  ru.csu.iit.master2026.oot.class07base.facade.LogProvider
    → ...facade.MemoryLogProvider
```

<div class="quote">

> *Provide a unified interface to a set of interfaces in a subsystem. Facade defines a higher-level interface that makes the subsystem easier to use.*

Предоставляет единый интерфейс к набору интерфейсов подсистемы. Фасад определяет интерфейс более высокого уровня, который упрощает работу с подсистемой. <span class="opacity-50 text-xs">(пер. наш)</span>

<div class="quote-src">Gamma E. et al. Design Patterns. — Addison-Wesley, 1994. «Facade», Intent. Категория — структурный</div>

</div>

<div class="callout text-sm">

`Log` — порт для кода приложения, `LogProvider` — порт для реализаций. Какой адаптер работает, решает **classpath**: `ServiceLoader` — точка включения компоновочного шва из занятия 6.

</div>

</div>

---
layout: two-cols
commit: "e9e7daa"
---

# SLF4J

```java
public class Checkout {
    private static final Logger log =
            LoggerFactory.getLogger(Checkout.class);

    public void pay(String orderId, long rubles) {
        // {} — строка собирается, только если INFO включён
        log.info("Оплата {} на {} руб.", orderId, rubles);
    }
}
```

```xml
<artifactId>slf4j-api</artifactId>       <!-- порт -->
<artifactId>slf4j-simple</artifactId>    <!-- адаптер порта -->
<scope>test</scope>                      <!-- или logback -->
```

```java
assertThat(ServiceLoader
        .load(SLF4JServiceProvider.class).stream())
        .extracting(p -> p.type().getName())
        .containsExactly(
                "org.slf4j.simple.SimpleServiceProvider");
```

::right::

<div class="pl-8 pt-2">

Simple Logging **Facade** for Java — устроен как наш `Logs`:

| | `Logs` | SLF4J |
|---|---|---|
| точка входа | `Logs.get` | `LoggerFactory.getLogger` |
| порт кода | `Log` | `Logger` |
| порт реализаций | `LogProvider` | `SLF4JServiceProvider` |
| поиск | `ServiceLoader` | `ServiceLoader` |
| нет адаптера | NOP | NOP + предупреждение |

```text
// class07OrderFlow: ArchUnit пишет через SLF4J,
// привязки в модуле нет
SLF4J(W): No SLF4J providers were found.
SLF4J(W): Defaulting to no-operation (NOP) logger
```

<div class="text-sm opacity-60 mt-1">
Мосты <code>jul-to-slf4j</code>, <code>jcl-over-slf4j</code> — адаптеры в обратную сторону: чужие API журналов уходят в SLF4J.
</div>

</div>

---
layout: default
---

# Итоги части 2

<div class="mt-6 text-lg leading-relaxed">

<div class="mb-5"><span class="accent font-bold">①</span> База пришла третьей реализацией порта: сценарии, порты и отчёты не изменились.</div>

<div class="mb-5"><span class="accent font-bold">②</span> Адаптер собирает объект через тот же строитель и те же переходы: инварианты домена держатся и при чтении из базы.</div>

<div class="mb-5"><span class="accent font-bold">③</span> Контрактный тест проверяет подстановку адаптеров. Фейк может быть снисходительнее настоящего хранилища.</div>

<div class="mb-5"><span class="accent font-bold">④</span> SLF4J — порты и адаптеры внутри библиотеки: фасад для кода, привязка на classpath.</div>

</div>

---
layout: section
---

# Итоги курса

## Паттерны на одном проекте

---
layout: default
---

# Курс на OrderFlow

| Занятие | Паттерн / принцип | Где в OrderFlow |
|---|---|---|
| 1 | значимый объект, сущность; порт | `Money` / `Order`, `Customer`; `OrderRepository`, `Notifier` |
| 2 | стратегия, шаблонный метод, состояние, итератор, строитель; LSP | `DeliveryTariff`, `Promo`; `SalesReport`; `OrderStatus`; `Order`; `Order.Builder` |
| 3 | абстрактная фабрика, компоновщик; адаптер, декоратор | `Infrastructure`; `CompositeNotifier`; SMS-шлюз и повтор при сбое (ДЗ2) |
| 4 | ISP, DIP; внедрение зависимостей; наблюдатель, цепочка | `OrderHistory`; порты в `app`; Spring-контекст, события и фильтры (ДЗ2) |
| 6 | тестовые двойники, шов | фейк `InMemoryOrderRepository`; `Clock` в `PlaceOrder` |
| 7 | порт и адаптер порта, корень композиции; фасад | `JdbcOrderRepository`; `boot.Main`; SLF4J |

<div class="callout text-sm mt-2" style="padding-top: 0.4rem; padding-bottom: 0.4rem">

Каждый паттерн пришёл с требованием: новый тариф, промокоды, SMS, база, тест с часами. **Паттерн — ответ на изменение**. OrderFlow менялся весь курс и остался кодом, который легко менять дальше.

</div>

---
layout: two-cols
---

# SOLID и правило зависимостей

```text
┌──────────────── boot ─────────────────┐
│ ┌────────────── infra ──────────────┐ │
│ │ ┌──────────── app ──────────────┐ │ │
│ │ │ ┌────────── domain ─────────┐ │ │ │
│ │ │ │ Order, Money, OrderStatus │ │ │ │
│ │ │ └───────────────────────────┘ │ │ │
│ │ │ сценарии, порты               │ │ │
│ │ └───────────────────────────────┘ │ │
│ │ адаптеры портов                   │ │
│ └───────────────────────────────────┘ │
│ корень композиции                     │
└───────────────────────────────────────┘
      стрелки в коде — только внутрь
```

::right::

<div class="pl-8 pt-2 text-sm">

- **S** — у `Order` правила заказа, у `ConsoleNotifier` тексты поддержки: разные причины для изменения
- **O** — новый тариф — новый класс; `Order` не меняется
- **L** — контрактный тест: два хранилища, один контракт
- **I** — `OrderHistory` для отчётов вместо всего `OrderRepository`
- **D** — порты в `app`, адаптеры в `infra`; на уровне пакетов это правило зависимостей

<div class="callout mt-6">

Принципы SOLID — про классы, правило зависимостей — про пакеты и модули. Это одна мысль на двух масштабах: **детали зависят от политики**.

</div>

</div>

---
layout: default
---

# Что читать дальше

<div class="grid grid-cols-2 gap-10 mt-6 text-sm">

<div>

**Проектирование объектов**

- Гамма и др. Паттерны проектирования — источник всех паттернов курса
- Блох. Java: эффективное программирование — `equals`, строители, фабрики в JDK
- Фаулер. Рефакторинг — как OrderFlow шёл от `legacy` шагами
- Физерс. Эффективная работа с унаследованным кодом — швы и тесты для legacy

</div>

<div>

**Архитектура**

- Мартин. Чистая архитектура — правило зависимостей, компоненты
- Фаулер. Шаблоны корпоративных приложений — хранилище, отображатель данных, слои
- Cockburn A. Hexagonal Architecture — статья, 2005
- Мейер. Объектно-ориентированное конструирование — контракты и инварианты

</div>

</div>

<div class="text-sm opacity-60 mt-6">
Полные ссылки — в README курса, раздел «Литература».
</div>

---
layout: two-cols
commit: "dca0ae2"
---

<div class="text-sm accent font-bold mb-2">Совместная задача · у экрана</div>

# `JdbcInfrastructure`

```java
// сейчас: одно семейство
public class Main {
    public static void main(String[] args) {
        Infrastructure infra = new ConsoleInfrastructure();
        ...
    }
}

// хотим так
// java ... boot.Main          → заказы в памяти
// java ... boot.Main --db     → заказы в H2
```

::right::

<div class="pl-8 pt-12">

<div class="callout text-sm">

Напишите третье семейство абстрактной фабрики: заказы в H2, уведомления как в `ConsoleInfrastructure`. `boot.Main` выбирает семейство по аргументу, вывод тот же.

- Где задать URL базы — в адаптере, в семействе, в `boot`?
- Что изменилось в `boot`, что в `app`? Проверьте `git diff --stat`
- Как проверить тестом, что вывод тот же?
- Уберите `DB_CLOSE_DELAY=-1` или возьмите `jdbc:h2:./orders`. Что станет с заказами при перезапуске и с номерами `ORD-n`?

</div>

</div>

<!--
Проверено: с JdbcOrderRepository вывод Main совпадает с выводом class06OrderFlow построчно.
Файловая база при повторном запуске продолжит последовательность: ORD-5…ORD-8, и в отчёте окажется 8 заказов.
-->

---
layout: two-cols
commit: "2ca6059"
---

<div class="text-sm accent font-bold mb-2">Совместная задача · у экрана</div>

# Своё правило ArchUnit

```java
// уже есть в ArchitectureTest
@Test void domain_ни_от_кого_не_зависит() { ... }
@Test void app_не_зависит_от_infra() { ... }
@Test void сторонний_клиент_видит_только_infra() { ... }
@Test void от_корня_композиции_не_зависит_никто() { ... }

// добавить
@Test void app_не_использует_java_sql() { ... }
@Test void адаптеры_в_infra_не_зовут_друг_друга() { ... }
```

::right::

<div class="pl-8 pt-12">

<div class="callout text-sm">

Напишите одно из правил. Сначала **нарушьте** его руками — например, `PayOrder` бросает `SQLException` — и прочитайте сообщение ArchUnit. Затем верните код.

- `ConsoleInfrastructure` создаёт `ConsoleNotifier` — это «адаптер зовёт адаптер»? Как сформулировать правило, чтобы семейства были исключением?
- `CompositeNotifier` лежит в `app`. Он адаптер или часть ядра?
- Правило о `java.sql` нужно и для `domain`? Как не повторять его дважды?

</div>

</div>

---
layout: default
---

# Что уносим с занятия

<div class="mt-6 text-lg leading-relaxed">

<div class="mb-5"><span class="accent font-bold">①</span> Правило зависимостей: стрелки в исходном коде идут внутрь, к домену. Слои его не гарантируют.</div>

<div class="mb-5"><span class="accent font-bold">②</span> Порт — в ядре, адаптер порта — снаружи, сборка — в корне композиции. Новая технология — новый адаптер.</div>

<div class="mb-5"><span class="accent font-bold">③</span> Архитектура проверяется тестами: ArchUnit для зависимостей, контрактный тест для подстановки адаптеров.</div>

<div class="mb-5"><span class="accent font-bold">④</span> SLF4J, JDBC, <code>ServiceLoader</code> — порты и адаптеры в JDK и библиотеках: код видит API, реализацию выбирает classpath.</div>

</div>

---
layout: end
---

# Дальше

Занятие 8 · Разбор ДЗ

Вопросы по материалу — в чате курса
