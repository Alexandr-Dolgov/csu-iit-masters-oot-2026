---
theme: default
title: Занятие 6 · Тестируемость
info: |
  Занятие 6 курса «Объектно-ориентированные технологии»
  Магистратура ЧелГУ, 1 курс, 1 семестр

  Программы: 09.04.04 «Программная инженерия», 02.04.02 «ФИИТ»
class: text-left
highlighter: shiki
lineNumbers: false
transition: slide-left
slideNumbers: true
exportFilename: ООТ-06
---

# Занятие 6

## Тестируемость

<div class="pt-10 text-sm opacity-60">
Объектно-ориентированные технологии
</div>

<div class="text-sm opacity-50">
Магистратура. Институт информационных технологий. ЧелГУ
<br> · 09.04.04 «Программная инженерия»
<br> · 02.04.02 «Фундаментальная информатика и информационные технологии»
</div>

<!--
Код: модули class06base (теория, демо — тесты) и class06OrderFlow (OrderFlow).
Хэш внизу слайда — git checkout <hash>, состояние кода для слайда.
Бюджет: демо ~110 мин (часть 1 — 60, часть 2 — 30, остальное — 20), совместные задачи — 60–75 мин.
Если затягивается — сократить слайды «Встроенные расширения» и «Самодельный мок» до одной фразы.
-->

---
layout: default
---

# План занятия

<div class="grid grid-cols-2 gap-10 mt-6">

<div>

### Часть 1 · двойники и швы

- зачем тесту подменять зависимости
- пять тестовых двойников
- Mockito и хрупкие тесты
- шов в унаследованном коде
- часы `Clock` как шов в OrderFlow

</div>

<div>

### Часть 2 · фреймворк, который расширяют

- фреймворк зовёт ваш код
- JUnit 5 Extension Model, `ParameterResolver`
- своё расширение
- как устроен Mockito: прокси и ByteBuddy
- совместные задачи: двойники и `@FixedClock`

</div>

</div>

---
layout: default
---

# С прошлого занятия

<div class="mt-6 text-lg leading-relaxed">

<div class="mb-5"><span class="accent font-bold">①</span> Зависимости приходят <b>через конструктор</b> — сборка становится отдельной задачей.</div>

<div class="mb-5"><span class="accent font-bold">②</span> Узкий интерфейс подменяется <b>одной лямбдой</b>: <code>OrderHistory history = () -> List.of(order)</code>.</div>

<div class="mb-5"><span class="accent font-bold">③</span> Прокси перехватывает вызов и решает, что с ним сделать, — так работают <code>@Transactional</code> и AOP.</div>

</div>

<div class="callout mt-8">

Сегодня все три пункта сойдутся в тестах. Внедрение через конструктор даёт место, куда тест подставит свою зависимость. Узкий интерфейс делает подстановку дешёвой. Прокси — то, из чего сделан Mockito. **Тестируемость — следствие тех же решений, что и гибкость.**

</div>

---
layout: section
---

# Часть 1

## Двойники и швы

---
layout: two-cols
commit: "49fe13f"
---

# Зачем подменять

```java
/** Сброс пароля: письмо со ссылкой,
    затем новый пароль по токену из ссылки. */
public final class PasswordReset {

    public PasswordReset(Users users,       // база
                         TokenStore tokens, // база
                         Mailer mailer,     // SMTP
                         AuditLog audit) {  // журнал
        ...
    }

    public void requestReset(String email) {
        Optional<User> user = users.findByEmail(email);
        if (user.isEmpty()) {
            return;   // не подсказываем, есть ли такой
        }
        String token = tokens.issue(user.get().id());
        mailer.send(email, "Сброс пароля",
                "https://shop.example/reset?token=" + token);
    }
}
```

::right::

<div class="pl-8 pt-4">

Что проверить: неизвестному адресу письма нет, известному — письмо со ссылкой.

С настоящими зависимостями такой тест:

- **медленный** — база и SMTP-сервер
- **недетерминированный** — сеть, время, чужие данные
- **с последствиями** — письмо уйдёт живому человеку
- **слепой** — как узнать, что письмо отправлено?

<div class="callout text-sm mt-6">

**Тестовый двойник** — объект, подменяющий в тесте настоящую зависимость. Как каскадёр-дублёр в кино.

</div>

</div>

---
layout: default
---

# Пять двойников

| Двойник          | Что делает                                                       | В `PasswordReset`         | Проверяем        |
|------------------|------------------------------------------------------------------|---------------------------|------------------|
| **Пустышка** (dummy) | заполняет параметр; на этом пути её не вызывают              | `DummyAuditLog`           | —                |
| **Заглушка** (stub)  | отвечает заготовкой                                          | `StubUsers`               | результат        |
| **Шпион** (spy)      | заглушка, которая запоминает вызовы; проверяет их тест       | `SpyMailer`               | состояние шпиона |
| **Мок** (mock)       | получает ожидания до действия и проверяет их сам             | `MockMailer`              | вызовы           |
| **Фейк** (fake)      | работающая реализация с упрощением                           | `InMemoryTokenStore`      | результат        |

<div class="grid grid-cols-2 gap-10 mt-6">

<div class="callout text-sm">

Заглушка и пустышка обслуживают **вход** тестируемого объекта: дают ему то, что нужно для работы. Шпион и мок смотрят на **выход**: что объект сделал с зависимостью.

</div>

<div class="text-sm opacity-70">

«Мок» в разговоре часто зовут любой двойник, и Mockito называет так всё, что создаёт `mock()`. В курсе мок — только двойник, который проверяет вызовы. Родовое слово — **двойник**.

</div>

</div>

---
layout: two-cols
commit: "49fe13f"
---

# Пустышка и заглушка

```java
/** Пустышка: нужна, чтобы заполнить параметр.
    Вызов — ошибка теста. */
class DummyAuditLog implements AuditLog {
    public void record(String event) {
        throw new AssertionError(
                "пустышку не должны вызывать");
    }
}

/** Заглушка: на вопрос — заготовленный ответ. */
class StubUsers implements Users {
    private final User user;

    public Optional<User> findByEmail(String email) {
        return Optional.ofNullable(user)
                .filter(u -> u.email().equals(email));
    }
    public void changePassword(String id, String pwd) { }
}
```

::right::

<div class="pl-8 pt-16">

```java
@Test
void заглушка_отвечает_заготовкой_...() {
    SpyMailer mailer = new SpyMailer();
    PasswordReset reset = new PasswordReset(
            new StubUsers(null),      // никого нет
            new InMemoryTokenStore(),
            mailer,
            new DummyAuditLog());     // журнал не нужен

    reset.requestReset("anna@example.ru");

    assertThat(mailer.sent).isEmpty();
}
```

<div class="callout text-sm mt-4">

`requestReset` журнал не пишет — `AuditLog` здесь только ради конструктора. Пустышка, которая бросает исключение, заодно проверяет: этот путь журнал не трогает.

</div>

</div>

---
layout: two-cols
commit: "49fe13f"
---

# Шпион и мок

```java
/** Шпион: запоминает письма.
    Что проверить, решает тест — после действия. */
class SpyMailer implements Mailer {
    final List<Letter> sent = new ArrayList<>();

    public void send(String to, String subject, String body) {
        sent.add(new Letter(to, subject, body));
    }
}

reset.requestReset("anna@example.ru");

assertThat(spy.sent).containsExactly(new Letter(
        "anna@example.ru", "Сброс пароля",
        "https://shop.example/reset?token=t1"));
```

::right::

<div class="pl-8 pt-16">

```java
/** Мок: ожидания — до действия, проверяет сам. */
class MockMailer implements Mailer {
    MockMailer expectLetter(String to, String subject) {...}

    public void send(String to, String subject, String body) {
        // письмо не из ожиданий — AssertionError сразу
    }
    void verify() { /* все ожидания сбылись? */ }
}

MockMailer mock = new MockMailer()
        .expectLetter("anna@example.ru", "Сброс пароля");
reset.requestReset("anna@example.ru");
mock.verify();
```

<div class="callout text-sm mt-3">

Шпион — **проверка состояния**: тест смотрит, что накопилось. Мок — **проверка поведения**: какие были вызовы. Мок падает на неожиданном вызове сразу — стек ведёт к месту ошибки.

</div>

</div>

---
layout: two-cols
commit: "49fe13f"
---

# Фейк

```java
/** Фейк: работающая реализация с упрощением —
    в памяти, без базы и без срока жизни. */
class InMemoryTokenStore implements TokenStore {

    private final Map<String, String> owners = new HashMap<>();
    private int next = 1;

    public String issue(String userId) {
        String token = "t" + next++;
        owners.put(token, userId);
        return token;
    }

    public Optional<String> redeem(String token) {
        return Optional.ofNullable(owners.remove(token));
    }
}
```

::right::

<div class="pl-8 pt-16">

```java
@Test
void фейк_работает_по_настоящему_токен_одноразовый() {
    ...
    reset.requestReset("anna@example.ru");
    String token = ...;   // из письма шпиона

    assertThat(reset.confirm(token, "n3w-pa55")).isTrue();
    assertThat(reset.confirm(token, "n3w-pa55")).isFalse();
}
```

<div class="callout text-sm mt-4">

Фейк хранит состояние между вызовами — и тест проверяет **сценарий целиком**: выдал токен, погасил, второй раз не сработало. Заглушке на такой тест пришлось бы заранее знать каждый ответ.

</div>

<div class="text-sm opacity-60 mt-3">
Фейк в OrderFlow есть с занятия 1: <code>InMemoryOrderRepository</code>.
</div>

</div>

---
layout: default
---

# Из литературы: двойники

<div class="quote">

> *Mocks are what we are talking about here: objects pre-programmed with expectations which form a specification of the calls they are expected to receive.*

Моки — это объекты, заранее запрограммированные ожиданиями, которые составляют спецификацию вызовов, которые они должны получить. <span class="opacity-50 text-xs">(пер. наш)</span>

<div class="quote-src">Fowler M. Mocks Aren't Stubs. — martinfowler.com, 2007. Классификация двойников — по Meszaros G. xUnit Test Patterns: Refactoring Test Code. — Addison-Wesley, 2007. ISBN 978-0-13-149505-0</div>

</div>

<div class="grid grid-cols-2 gap-10 mt-6">

<div class="text-sm">

**Две школы**

- *классическая*: настоящие объекты где можно, двойники — только для неудобных зависимостей; проверка состояния
- *мокистская*: каждого соседа — моком; проверка поведения, тест описывает взаимодействие

</div>

<div class="callout text-sm">

Фаулер: проверка поведения связывает тест с **реализацией**. Чем больше тест знает о вызовах, тем чаще он падает от рефакторинга, который поведение не менял.

</div>

</div>

---
layout: two-cols
commit: "0f312dd"
---

# Двойники в OrderFlow

```java
/** Пустышка: заполняет параметр конструктора. */
static final class DummyNotifier implements Notifier {
    public void orderPlaced(Order o) {
        throw new AssertionError("пустышку вызвали"); }
    ...   // и остальные три метода
}

/** Заглушка: на nextId — заготовленный номер. */
static final class FixedIdRepository
        implements OrderRepository {
    public OrderId nextId() { return new OrderId("ORD-42"); }
    public void save(Order order) { }
    ...
}

@Test
void пустышка_пустой_заказ_не_оформлен_уведомлять_некого() {
    var placeOrder = new PlaceOrder(
            new FixedIdRepository(), new DummyNotifier());

    assertThatThrownBy(() -> placeOrder.place(Order.builder()
            .customer(anna).delivery(new CourierDelivery())))
            .hasMessage("Заказ не может быть пустым");
}
```

::right::

<div class="pl-8 pt-16">

| Двойник  | В OrderFlow                                  |
|----------|----------------------------------------------|
| пустышка | `DummyNotifier`                              |
| заглушка | `FixedIdRepository`                          |
| шпион    | `RecordingNotifier` — с занятия 1            |
| фейк     | `InMemoryOrderRepository` — с занятия 1      |

<div class="callout text-sm mt-4">

Шпион и фейк появились ещё на занятии 1 — сами собой. Сценарии получают порты **через конструктор**, и тесту осталось только передать свои реализации.

</div>

<div class="text-sm opacity-60 mt-3">
Четыре пустых метода у <code>DummyNotifier</code> — плата за широкий <code>Notifier</code>. Вспомните ISP.
</div>

</div>

---
layout: two-cols
commit: "fb11d2e"
---

# Mockito

```java
@ExtendWith(MockitoExtension.class)
class MockitoTest {
    @Mock Users users;
    @Mock TokenStore tokens;
    @Mock Mailer mailer;
    @Mock AuditLog audit;

    @Test
    void заглушка_when_thenReturn_мок_verify() {
        when(users.findByEmail("anna@example.ru"))   // заглушка
                .thenReturn(Optional.of(anna));
        when(tokens.issue("u-1")).thenReturn("t1");

        new PasswordReset(users, tokens, mailer, audit)
                .requestReset("anna@example.ru");

        verify(mailer).send("anna@example.ru",       // мок
                "Сброс пароля",
                "https://shop.example/reset?token=t1");
        verifyNoInteractions(audit);                 // пустышка
    }
}
```

::right::

<div class="pl-8 pt-8">

Ненастроенный вызов возвращает «пустое»: `Optional.empty()`, `0`, `false`, пустой список.

```java
// хрупкий тест: фиксирует устройство метода
InOrder order = inOrder(users, tokens, mailer);
order.verify(users).findByEmail("anna@example.ru");
order.verify(tokens).issue("u-1");
order.verify(mailer).send(eq("anna@example.ru"), ...);
verifyNoMoreInteractions(users, tokens, mailer, audit);
```

<div class="callout text-sm mt-3">

Добавьте в `requestReset` кеш или второй запрос в базу — тест упадёт, хотя письмо клиенту то же. **Проверяйте то, что видит клиент**: письмо отправлено. Порядок и число вызовов — только если они и есть требование.

</div>

<div class="text-sm opacity-60 mt-2">
OrderFlow на Mockito — <a href="https://github.com/Alexandr-Dolgov/csu-iit-masters-oot-2026/commit/a64d585" target="_blank" rel="noopener"><code>a64d585</code></a>.
</div>

</div>

---
layout: default
---

# Из литературы: шов

<div class="quote">

> *A seam is a place where you can alter behavior in your program without editing in that place.*

Шов — место, где можно изменить поведение программы, не правя код в этом месте. <span class="opacity-50 text-xs">(пер. наш)</span>

<div class="quote-src">Feathers M. Working Effectively with Legacy Code. — Prentice Hall, 2004. ISBN 0-13-117705-2. Ch. 4 «The Seam Model»</div>

</div>

<div class="grid grid-cols-2 gap-10 mt-6">

<div class="text-sm">

**Виды швов в Java**

- *объектный*: вызов виртуального метода или метода интерфейса — подставляем другой объект
- *компоновочный*: другой класс с тем же именем в classpath теста

У каждого шва есть **точка включения** — место, где решают, какое поведение взять: конструктор, фабрика, classpath.

</div>

<div class="callout text-sm">

Унаследованный код по Физерсу — код **без тестов**. Чтобы его безопасно менять, нужны тесты; чтобы написать тесты, нужны швы; чтобы сделать швы, код придётся менять. Первые правки — минимальные и механические.

</div>

</div>

---
layout: two-cols
commit: "1f12467"
---

# Legacy без шва

```java
/** Legacy: ночная рассылка счетов. Писали без тестов. */
public class BillingJob {

    /** Сколько счетов отправлено.
        Нулевые счета не отправляются. */
    public int run(List<Invoice> invoices) {
        SmtpClient smtp =
                new SmtpClient("smtp.shop.example", 25);
        int sent = 0;
        for (Invoice invoice : invoices) {
            if (invoice.rubles() > 0) {
                smtp.send(invoice.email(), "Счёт " + ...);
                sent++;
            }
        }
        return sent;
    }
}
```

::right::

<div class="pl-8 pt-16">

```java
@Test
void legacy_без_шва_тест_упирается_в_сеть() {
    assertThatThrownBy(
            () -> new BillingJob().run(invoices))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage(
                "Нет соединения с smtp.shop.example:25");
}
```

<div class="callout text-sm mt-4">

Проверить хотим правило «нулевые счета не отправляются». Но `new SmtpClient` стоит **внутри** `run`: подставить другую почту негде. `SmtpClient` — чужая библиотека, её не поправить.

</div>

<div class="text-sm opacity-60 mt-3">
Как <code>legacy.Main</code> на занятии 1: <code>new</code> внутри — зависимость намертво.
</div>

</div>

---
layout: two-cols
commit: "96011a7"
---

# Subclass and Override

```java
public class BillingJob {

    private SmtpClient smtp;

    public int run(List<Invoice> invoices) {
        ...
            if (invoice.rubles() > 0) {
                send(invoice.email(), "Счёт " + ...);
                sent++;
            }
        ...
    }

    /** Шов. Соединение — при первом письме. */
    protected void send(String to, String text) {
        if (smtp == null) {
            smtp = new SmtpClient("smtp.shop.example", 25);
        }
        smtp.send(to, text);
    }
}
```

::right::

<div class="pl-8 pt-12">

```java
/** Подкласс только для теста. */
static class TestingBillingJob extends BillingJob {
    final List<String> sent = new ArrayList<>();

    @Override
    protected void send(String to, String text) {
        sent.add(to + ": " + text);
    }
}

TestingBillingJob job = new TestingBillingJob();
assertThat(job.run(invoices)).isEqualTo(1);
assertThat(job.sent).containsExactly(
        "anna@example.ru: Счёт INV-1: 3490 руб.");
```

<div class="callout text-sm mt-3">

**Объектный шов** (Subclass and Override Method): тест подменяет виртуальный `send` подклассом, правило в `run` не тронуто. Цена: класс не `final`, метод не `private` — временная опора до лучшего шва.

</div>

</div>

---
layout: two-cols
commit: "bf4bbe9"
---

# Parameterize Constructor

```java
/** Выделенный интерфейс (Extract Interface). */
public interface Mail {
    void send(String to, String text);
}

public class BillingJob {
    private final Mail mail;

    /** Старый конструктор — для старых вызовов. */
    public BillingJob() {
        this(new SmtpMail("smtp.shop.example", 25));
    }

    public BillingJob(Mail mail) {
        this.mail = mail;
    }

    public int run(List<Invoice> invoices) {
        ... mail.send(invoice.email(), "Счёт " + ...); ...
    }
}
```

::right::

<div class="pl-8 pt-4">

```java
@Test
void почта_через_конструктор_двойник_лямбда() {
    List<String> sent = new ArrayList<>();
    BillingJob job = new BillingJob(
            (to, text) -> sent.add(to + ": " + text));

    assertThat(job.run(invoices)).isEqualTo(1);
    assertThat(sent).containsExactly(
            "anna@example.ru: Счёт INV-1: 3490 руб.");
}
```

<div class="callout text-sm mt-4">

Зависимость приходит **через конструктор**, тестовый подкласс больше не нужен. Старый конструктор без параметров подставляет настоящую почту — вызывающий код не меняется. `SmtpMail` — адаптер чужого `SmtpClient` к `Mail`.

</div>

<div class="text-sm opacity-60 mt-3">
Это то же внедрение зависимостей с занятия 4 — только сделанное задним числом.
</div>

</div>

---
layout: two-cols
commit: "37eeb0e"
---

# Новогодний промокод

```java
public enum Promo {
    ...
    /** −15% на товары. Действует по 31.12.2026. */
    NEWYEAR15 {
        public Money apply(Money goods) { ... }

        @Override
        public boolean validOn(LocalDate date) {
            return !date.isAfter(LocalDate.of(2026, 12, 31));
        }
    };
}

public Order place(Order.Builder draft) {
    Order order = draft.build(orders.nextId());
    if (!order.promo().validOn(LocalDate.now())) {
        throw new IllegalArgumentException(
                "Промокод " + order.promo() + " истёк");
    }
    ...
}
```

::right::

<div class="pl-8 pt-16">

```java
@Test
void новогодний_промокод_действует() {
    // Тест-бомба: 1 января 2027 года он упадёт,
    // хотя код никто не трогал
    ...place(... .promo(Promo.NEWYEAR15));

    assertThat(notifier.events)
            .containsExactly("placed ORD-1");
}
```

<div class="callout text-sm mt-4">

`LocalDate.now()` внутри сценария — **скрытая зависимость** от часов. Тест зелёный сегодня и красный после праздников. А тест «истёкший промокод отклоняется» не написать вовсе: в декабре «сейчас» не наступит 1 января.

</div>

<div class="text-sm opacity-60 mt-3">
<code>new SmtpClient</code> и <code>LocalDate.now()</code> — одна болезнь: объект сам достаёт зависимость.
</div>

</div>

---
layout: two-cols
commit: "a1c137c"
---

# Часы — шов

```java
public final class PlaceOrder {
    private final OrderRepository orders;
    private final Notifier notifier;
    private final Clock clock;

    public PlaceOrder(OrderRepository orders,
                      Notifier notifier, Clock clock) { ... }

    public Order place(Order.Builder draft) {
        Order order = draft.build(orders.nextId());
        if (!order.promo().validOn(LocalDate.now(clock))) {
            throw new IllegalArgumentException(...);
        }
        ...
    }
}

// Main: часы настоящие
new PlaceOrder(infra.orders(), infra.notifier(),
        Clock.systemDefaultZone());
```

::right::

<div class="pl-8 pt-4">

```java
/** Остановленные часы: «сегодня» одно в любой день. */
final class TestClocks {
    static final Clock DEC_31_LAST_MINUTE =
            at("2026-12-31T23:59:00+05:00");
    static final Clock JAN_1 =
            at("2027-01-01T00:00:00+05:00");

    static Clock at(String iso) {
        return Clock.fixed(Instant.parse(iso), CHELYABINSK);
    }
}

new PlaceOrder(orders, notifier,
        TestClocks.DEC_31_LAST_MINUTE).place(...);
```

<div class="callout text-sm mt-3">

`java.time.Clock` — абстракция часов из JDK. `Clock.fixed` — заглушка: на «который час» отвечает заготовкой. Точка включения — `Main`; вывод `Main` прежний.

</div>

</div>

---
layout: default
---

# Итоги части 1

<div class="mt-6 text-lg leading-relaxed">

<div class="mb-5"><span class="accent font-bold">①</span> Двойник подменяет медленную, недетерминированную или внешнюю зависимость. Родовое слово — <b>двойник</b>; мок — один из пяти.</div>

<div class="mb-5"><span class="accent font-bold">②</span> Проверка состояния устойчивее проверки поведения. <code>verify</code> — когда вызов и есть результат: письмо, платёж, событие.</div>

<div class="mb-5"><span class="accent font-bold">③</span> Шов — место, где поведение подменяется без правки кода в этом месте. <code>new</code> и <code>now()</code> внутри метода шва не оставляют.</div>

<div class="mb-5"><span class="accent font-bold">④</span> Внедрение через конструктор — лучший шов. В legacy его вводят задним числом: подкласс, затем параметр конструктора.</div>

</div>

---
layout: section
---

# Часть 2

## Фреймворк, который расширяют

---
layout: default
---

# Фреймворк зовёт ваш код

<div class="quote">

> *When you use a toolkit (or a conventional subroutine library for that matter), you write the main body of the application and call the code you want to reuse. When you use a framework, you reuse the main body and write the code it calls.*

Используя библиотеку, вы пишете основную часть приложения и вызываете код, который хотите переиспользовать. Используя фреймворк, вы переиспользуете основную часть и пишете код, который она вызывает. <span class="opacity-50 text-xs">(пер. наш)</span>

<div class="quote-src">Gamma E., Helm R., Johnson R., Vlissides J. Design Patterns. — Addison-Wesley, 1994. ISBN 0-201-63361-2. Ch. 1, sect. 1.6 «How Design Patterns Solve Design Problems», «Frameworks»</div>

</div>

<div class="grid grid-cols-3 gap-6 mt-6 text-sm">

<div>

**Шаблонный метод** (занятие 2): каркас алгоритма — у родителя, шаги и операции-зацепки — у наследника.

</div>

<div>

**Контейнер Spring** (занятие 4): создаёт и связывает ваши объекты, `BeanPostProcessor` — точка расширения.

</div>

<div>

**JUnit**: находит ваши тесты и вызывает их. Сегодня — как встроиться в этот цикл.

</div>

</div>

---
layout: two-cols
---

# JUnit 5 Extension Model

```text
класс теста
├─ BeforeAllCallback
│
├─ для каждого теста:
│   ├─ TestInstancePostProcessor ← новый экземпляр класса
│   ├─ ExecutionCondition       ← запускать ли
│   ├─ BeforeEachCallback
│   ├─ @BeforeEach
│   ├─ BeforeTestExecutionCallback
│   ├─ ParameterResolver        ← параметры метода
│   ├─ @Test
│   ├─ TestExecutionExceptionHandler
│   ├─ AfterTestExecutionCallback
│   ├─ @AfterEach
│   └─ AfterEachCallback
│
└─ AfterAllCallback
```

::right::

<div class="pl-8 pt-12">

Расширение — класс, который реализует один или несколько интерфейсов-точек. Подключается так:

```java
@ExtendWith(MyExtension.class)
class SomeTest { ... }
```

<div class="callout text-sm mt-4">

Каждый интерфейс — **операция-зацепка** шаблонного метода «выполнить тест». Каркас — в JUnit, расширения только вставляют шаги. Расширений может быть много: JUnit вызывает их по очереди, как подписчиков наблюдателя.

</div>

<div class="text-sm opacity-60 mt-3">
Расширение создаётся одно на весь класс тестов. Состояние конкретного теста — в <code>ExtensionContext.Store</code>.
</div>

</div>

---
layout: two-cols
commit: "c94c7bd"
---

# Своё расширение

```java
public class CapturedOutputExtension implements
        BeforeEachCallback, AfterEachCallback,
        ParameterResolver {

    public void beforeEach(ExtensionContext ctx) {
        var buf = new ByteArrayOutputStream();
        store(ctx).put("original", System.out);
        store(ctx).put("captured", new CapturedOutput(buf));
        System.setOut(new PrintStream(buf, true, UTF_8));
    }
    public void afterEach(ExtensionContext ctx) {
        System.setOut(
                store(ctx).get("original", PrintStream.class));
    }
    public boolean supportsParameter(ParameterContext p, ...) {
        return p.getParameter().getType()
                == CapturedOutput.class;
    }
    public Object resolveParameter(..., ExtensionContext ctx) {
        return store(ctx).get("captured", ...);
    }
}
```

::right::

<div class="pl-8 pt-4">

```java
@ExtendWith(CapturedOutputExtension.class)
public @interface CaptureOutput { }

@CaptureOutput
class ExtensionTest {
    @Test
    void чек_проверяется_по_выводу(CapturedOutput output) {
        Receipt receipt = new Receipt();
        receipt.add("Чайник", 2490);
        receipt.add("Кружка", 350);
        receipt.close();

        assertThat(output.lines()).containsExactly(
                "Чайник — 2490 руб.", "Кружка — 350 руб.",
                "ИТОГО: 2840 руб.");
    }
}
```

<div class="callout text-sm mt-3">

`System.out` — глобальное состояние: подменили до теста — **обязаны** вернуть после. Тест просит параметр, подставляет его `ParameterResolver`.

</div>

</div>

---
layout: default
---

# Встроенное — тоже расширения

| Что пишете в тесте           | Кто это делает      | Точки расширения                                         |
|------------------------------|---------------------|----------------------------------------------------------|
| `void test(TestInfo info)`   | резолвер JUnit      | `ParameterResolver`                                      |
| `@TempDir Path dir`          | `TempDirectory`     | `BeforeEach…`, `ParameterResolver`; удаление — `Store`   |
| `@Disabled`                  | `DisabledCondition` | `ExecutionCondition`                                     |
| `@Timeout(5)`                | `TimeoutExtension`  | `InvocationInterceptor` — обёртка вокруг вызова          |
| `@Mock` + `MockitoExtension` | Mockito             | `BeforeEach…` — моки, `AfterEach…` — лишние заглушки     |
| `@SpringJUnitConfig`         | `SpringExtension`   | поднимает контекст, внедряет бины в тест                 |

<div class="callout text-sm mt-4">

`@TempDir` и `@Disabled` устроены так же, как наше расширение: ядро JUnit — каркас и точки расширения. `InvocationInterceptor` получает вызов теста и сам решает, когда его выполнить, — **декоратор** вокруг тела теста, как `@Transactional` вокруг метода бина.

</div>

---
layout: two-cols
commit: "3680e70"
---

# Как устроен мок

```java
/** Самодельный мок на динамическом прокси JDK (занятие 3). */
public final class HandMock implements InvocationHandler {

    public static <T> T mock(Class<T> type) {
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[]{type}, new HandMock()));
    }

    public Object invoke(Object p, Method m, Object[] a) {
        String key = m.getName() + "(" + ... + ")";
        calls.add(key);                        // шпион
        lastCall.set(new Call(this, key));     // для when
        return answers.containsKey(key)
                ? answers.get(key)             // заглушка
                : empty(m.getReturnType());    // пустое
    }

    public static <R> Stubbing<R> when(R ignored) {
        Call call = lastCall.get();
        return value -> call.mock.answers.put(call.key, value);
    }
}
```

::right::

<div class="pl-8 pt-16">

```java
Users users = mock(Users.class);
when(users.findByEmail("anna@example.ru"))
        .thenReturn(Optional.of(anna));
```

<div class="callout text-sm mt-4">

Как `when(...)` узнаёт, какой вызов настраивать? Аргумент `when` — результат **настоящего вызова мока**. Мок запомнил его последним, `thenReturn` настраивает именно его. В Mockito так же — поэтому `when` нельзя вызвать с обычным объектом.

</div>

```java
mock(PasswordReset.class);
// IllegalArgumentException:
// ...PasswordReset is not an interface
```

<div class="text-sm opacity-60 mt-2">
Прокси JDK реализует только интерфейсы — тот же предел, что у <code>BeanPostProcessor</code> на занятии 4.
</div>

</div>

---
layout: two-cols
commit: "3680e70"
---

# Mockito и ByteBuddy

```java
@Test
void mockito_мокает_класс_без_прокси_jdk() {
    PasswordReset reset =
            Mockito.mock(PasswordReset.class);  // final-класс

    Proxy.isProxyClass(reset.getClass());   // false
    reset.getClass() == PasswordReset.class; // true
    Mockito.mockingDetails(reset).isMock();  // true
}
```

<div class="text-sm mt-4">

**ByteBuddy** — библиотека генерации байт-кода. Mockito умеет два способа:

- **подкласс** (subclass mock maker): генерирует `PasswordReset$MockitoMock$…` и переопределяет методы. Как CGLIB у `@Configuration`. `final` так не замокать
- **инлайн** (inline mock maker, по умолчанию с Mockito 5): агент переписывает байт-код самого класса — каждый метод сначала спрашивает «я мок?»

</div>

::right::

<div class="pl-8 pt-12">

| Способ           | Интерфейс | Класс | `final` | Нужен агент |
|------------------|-----------|-------|---------|-------------|
| прокси JDK       | ✓         | —     | —       | —           |
| подкласс         | ✓         | ✓     | —       | —           |
| инлайн           | ✓         | ✓     | ✓       | ✓           |

```xml
<!-- pom.xml: агент Mockito подключён явно —
     JDK 21 предупреждает о самоприсоединении -->
<argLine>
  -javaagent:${org.mockito:mockito-core:jar}
</argLine>
```

<div class="callout text-sm mt-4">

Мок `final`-класса — удобство с ценой: агент в каждом прогоне, и тест не заметит, что зависимость стоило бы выделить в интерфейс. Сначала ищите шов в дизайне.

</div>

</div>

---
layout: two-cols
commit: "a1c137c"
---

<div class="text-sm accent font-bold mb-2">Совместная задача · у экрана</div>

# Истёкший промокод

```java
// сейчас в PlaceOrderTest: только «действует»
@Test
void новогодний_промокод_действует_31_декабря_в_23_59() {
    RecordingNotifier notifier = new RecordingNotifier();

    new PlaceOrder(new InMemoryOrderRepository(), notifier,
            TestClocks.DEC_31_LAST_MINUTE).place(...
            .promo(Promo.NEWYEAR15));

    assertThat(notifier.events)
            .containsExactly("placed ORD-1");
}
```

::right::

<div class="pl-8 pt-12">

<div class="callout text-sm">

Напишите тест: **1 января новогодний промокод отклоняется — заказ не сохранён, клиент не уведомлён.**

- Какой двойник взять для `Notifier`? Почему здесь хватит пустышки?
- Какой для хранилища: фейк или мок? Проверка состояния или поведения?
- То же на Mockito — что изменится в проверках?
- `nextId()` вызван до проверки промокода. Номер «сгорел»: это видно в тесте? Это ошибка?
- Граница 23:59 — по какому часовому поясу? Что, если часы в UTC?

</div>

</div>

<!--
Решение и разбор — в grading/class06/README.md (не в репозитории).
-->

---
layout: two-cols
commit: "c94c7bd"
---

<div class="text-sm accent font-bold mb-2">Совместная задача · у экрана</div>

# `@FixedClock`

```java
// хотим так: часы — параметром теста
@FixedClock("2026-12-10T10:00:00+05:00")
class PlaceOrderTest {

    @Test
    void заглушка_выдаёт_номер_заказа(Clock clock) { ... }

    @Test
    @FixedClock("2027-01-01T00:00:00+05:00")
    void новогодний_промокод_1_января_отклоняется(Clock clock) {
        new PlaceOrder(orders, notifier, clock)...
    }
}
```

<div class="text-sm opacity-60 mt-2">
Образец — <code>CapturedOutputExtension</code> и <code>@CaptureOutput</code> в <code>class06base</code>.
</div>

::right::

<div class="pl-8 pt-12">

<div class="callout text-sm">

Напишите расширение JUnit: `@FixedClock` на методе или классе, тест получает `Clock` параметром. Затем перепишите `PlaceOrderTest` без `TestClocks`.

- Какие точки расширения нужны? Нужны ли `BeforeEach`/`AfterEach` и `Store`, как в `CapturedOutputExtension`? Почему?
- Где расширению взять значение аннотации — с метода, с класса, в каком порядке?
- Параметр `Clock` есть, а `@FixedClock` нет — что должно произойти?
- `OrderScenariosTest` создаёт `PlaceOrder` в поле. Дойдёт ли туда параметр?

</div>

</div>

<!--
Решение и разбор — в grading/class06/README.md (не в репозитории).
Подсказка, если застряли: AnnotationSupport.findAnnotation(context.getTestMethod(), FixedClock.class).
-->

---
layout: default
---

# Что уносим с занятия

<div class="mt-6 text-lg leading-relaxed">

<div class="mb-5"><span class="accent font-bold">①</span> Пять двойников: пустышка, заглушка, шпион, мок, фейк. Проверка состояния устойчивее, <code>verify</code> — когда вызов и есть результат.</div>

<div class="mb-5"><span class="accent font-bold">②</span> Шов — место подмены без правки. Внедрение через конструктор — лучший шов; <code>new</code> и <code>now()</code> внутри метода его прячут.</div>

<div class="mb-5"><span class="accent font-bold">③</span> Фреймворк зовёт ваш код: JUnit — шаблонный метод с операциями-зацепками, расширения — наблюдатели и декораторы его цикла.</div>

<div class="mb-5"><span class="accent font-bold">④</span> Mockito — прокси из занятия 3: перехват, запись, заготовка. Для классов — подкласс или переписанный байт-код через ByteBuddy.</div>

</div>

---
layout: end
---

# Дальше

Занятие 7 · Архитектура

Вопросы по материалу — в чате курса
