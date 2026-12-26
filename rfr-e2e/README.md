# rfr-e2e

E2E-тесты Rangiffler: JUnit 6.1.3, Playwright Java 1.63 (`@UsePlaywright`), Allure 3, `JdbcClient` для фикстур.

## Запуск

```bash
./gradlew :rfr-e2e:installPlaywright # подготовка Chromium перед первым прогоном
./gradlew e2e                       # все тесты модуля
./gradlew :rfr-e2e:test             # тесты без обращения к стенду
./gradlew :rfr-e2e:e2e --tests '*TabTest'
./gradlew :rfr-e2e:e2e --tests '*RegistrationTest'
./gradlew :rfr-e2e:e2e --tests '*MainPageTest'
./gradlew :rfr-e2e:e2e --tests '*LoginNegativeTest'
./gradlew :rfr-e2e:e2e --tests '*ProfileTest'
./gradlew :rfr-e2e:allureReport      # rfr-e2e/build/reports/allure-report/allureReport/index.html
```

Стенд: MySQL `:3306`, `rfr-auth :9001`, `rfr-api :8081`, фронт `:3001` (см. корневой README).
Команды выполняются из корня проекта; тесты сами стенд не поднимают.
Перед первым классом с тегом `ui` расширение `StandReadinessExtension` ожидает готовности стенда, по умолчанию до 180 секунд на все сервисы. Для MySQL проверяется TCP-подключение, для авторизации и фронтенда — HTTP-ответ с кодом ниже 400, для GraphQL API — получение HTTP-ответа на POST `/graphql` с запросом `{__typename}`, включая ответ с ошибкой. При истечении тайм-аута диагностика перечисляет недоступные сервисы и команды их запуска; UI-сценарии не выполняются. Классы без тега `ui` эту проверку не запускают.
Для изменения времени ожидания передай `-Drfr.standTimeout=240`, для отключения проверки — `-Drfr.standCheck=false`.
Расширения зарегистрированы глобально через `META-INF/services/org.junit.jupiter.api.extension.Extension`: `AllureEnvironmentExtension`, `StandReadinessExtension`, `StandSchemaExtension`. Автообнаружение включено в `junit-platform.properties`, поэтому регистрация действует и при запуске UI-класса из IDE. В classpath-запуске [`ServiceLoader` сохраняет порядок строк внутри одного service-файла](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/ServiceLoader.html#load(java.lang.Class,java.lang.ClassLoader)); JUnit Jupiter 6.1.3 регистрирует обнаруженные расширения в этом порядке, а `BeforeAllCallback` вызывается в порядке регистрации. Поэтому проверка готовности завершается до сверки миграций; при её ошибке сверка не запускается. Эта гарантия опирается на совместную регистрацию расширений в одном файле.
Задача `e2e` зависит только от тестовой задачи модуля и не запускает `waitForStand`: ожиданием управляет JUnit внутри тестовой JVM.
Корневая задача `e2e` вызывает `:rfr-e2e:e2e`; задача модуля поддерживает фильтр `--tests` и выполняет все тесты, включая UI. Задача `:rfr-e2e:test` исключает тег `ui` и не требует стенда. Обе задачи исключают внутренние мишени с тегом `probe-target`. Тесты выполняются при каждом запуске: для задач настроено `outputs.upToDateWhen { false }`.
HTML-отчёт `e2e` — `rfr-e2e/build/reports/tests/e2e/index.html`, отчёт `test` — `rfr-e2e/build/reports/tests/test/index.html`.

## Конфигурация

`TestConfig` выбирает непустое системное свойство `-Drfr.<ключ>`, затем переменную окружения из таблицы, затем значение по умолчанию.
Gradle передаёт все `-Drfr.*` в тестовую JVM.

| Ключ | Переменная окружения | По умолчанию |
|---|---|---|
| `rfr.frontUrl` | `RFR_FRONT_URL` | `http://localhost:3001` |
| `rfr.authUrl` | `RFR_AUTH_URL` | `http://localhost:9001` |
| `rfr.apiUrl` | `RFR_API_URL` | `http://localhost:8081` |
| `rfr.dbUrl` | `RFR_DB_URL` | `jdbc:mysql://localhost:3306` (схема добавляется кодом) |
| `rfr.dbUser` | `RFR_DB_USER` | `root` |
| `rfr.dbPassword` | `RFR_DB_PASSWORD` | `secret` |
| `rfr.dbTimeout` | `RFR_DB_TIMEOUT` | `5` (положительное число секунд; получение и проверка соединения, подключение и чтение JDBC) |
| `rfr.browser` | `RFR_BROWSER` | `chromium` |
| `rfr.headless` | `RFR_HEADLESS` | `true` |
| `rfr.traces` | `RFR_TRACES` | `build/traces` относительно рабочего каталога тестовой JVM |
| `rfr.standCheck` | `RFR_STAND_CHECK` | `true` |
| `rfr.standTimeout` | `RFR_STAND_TIMEOUT` | `180` (положительное число секунд) |
| `rfr.commit` | `RFR_COMMIT` | Gradle передаёт результат `git rev-parse --short HEAD`; вне Gradle — `unknown` |

## Окружение в Allure

`AllureEnvironmentExtension` активируется только для классов с тегом `ui`. После UI-прогона `afterSuite()` записывает `environment.properties` в каталог из системного свойства `allure.results.directory`. Прогон без UI не запрашивает версии из БД и не записывает файл. По умолчанию Gradle использует `rfr-e2e/build/allure-results`; при прямом запуске JUnit из корня проекта используется тот же относительный путь. Переопределение `-Dallure.results.directory=<каталог>` поддерживает и Gradle.

Файл содержит `frontUrl`, `authUrl`, `apiUrl`, `browser`, `headless`, `commit`, `rangiffler-auth.version` и `rangiffler-api.version`. Версии читаются через `Migrations.currentVersion()` из текущего состояния Flyway после прогона; при недоступной схеме записывается `unavailable`, при отсутствии текущей версии — `0`. Само расширение Git не запускает.

Расширение окружения стоит первым, потому что JUnit прекращает цепочку `beforeAll` после первой ошибки. Его вызов заранее регистрирует `SuiteRun` в корневом `ExtensionContext.Store`; при закрытии Store вызывается `afterSuite`, даже если последующее расширение не смогло подготовить стенд. Если поставить расширение окружения после упавшего, ресурс не зарегистрируется и файл не появится. Это поведение проверяет `AllureEnvironmentExtensionTest` через EngineTestKit.

Мишень с настоящим `AllureEnvironmentExtension` запускается в отдельной JVM и проверяет все восемь рабочих ключей. Проба зависшего SQL использует TCP-сервер на эфемерном порту: он завершает рукопожатие MySQL и не отвечает на запрос. При `rfr.dbTimeout=1` расширение должно завершить чтение обеих схем и записать `unavailable`; дочерняя JVM, соединения и задачи сервера принадлежат пробе и освобождаются при её завершении.

Для просмотра отчёта из корня проекта выполни `./gradlew allureServe`.

## Трассировка UI-тестов

`@UiTest` подключает `BrowserTracingExtension`: запись screenshots, snapshots и sources начинается до `@BeforeEach` и завершается в `afterTestExecution`, до `@AfterEach`. Для каждого контекста `@Session` запись начинается до входа через UI и завершается в том же callback. При падении тела теста Allure получает вложение `Playwright trace` основного контекста и `Playwright trace (session <индекс параметра>)` каждой сессии. Временные ZIP из `rfr-e2e/build/traces` удаляются после прикрепления. Успешные и прерванные тесты архив не сохраняют; ошибки `@BeforeEach` и `@AfterEach` не приводят к вложению trace. Основным контекстом браузера владеет `@UsePlaywright`, контекстами сессий — фикстуры в Store `SessionExtension`.

Для просмотра скачай ZIP-вложение из Allure и из корня проекта выполни `./gradlew :rfr-e2e:showTrace -Ptrace=/путь/к/trace.zip`. Путь может быть абсолютным или относительным к корню проекта. Задача открывает архив через Playwright Trace Viewer.

Gradle задаёт `PLAYWRIGHT_JAVA_SRC` с каталогами тестовых Java-исходников, чтобы они попадали в архив. При прямом запуске из IDE эту переменную нужно задать в конфигурации запуска: абсолютный путь к `rfr-e2e/src/test/java`.

## Архитектура

Один source set `src/test`, пакет `io.student.rangiffler`:

| Пакет | Что лежит |
|---|---|
| `config` | `TestConfig` — единственная точка чтения настроек |
| `jupiter` | аннотации `@User`, `@Session`, расширения `UserExtension`, `SessionExtension`, внутренние пробы `probe` |
| `data` | records тестовых данных, включая `TestUser`; `fixture` — `UserFixture` и её реализации; `db` — объекты записей и доступ к БД |
| `session` | records `GuestSession`, `UserSession`; `fixture` — контракт `SessionFixture` и владельцы дополнительных браузерных контекстов |
| `network` | GraphQL-запросы и ожидания; `GqlStubs` — обработчики своего BrowserContext; `HeldOperation` удерживает запросы, `StubbedOperation` подменяет ответ целиком, `PatchedOperation` меняет значения настоящего ответа по JsonPath, сохраняя статус и заголовки |
| `utils` | статические утилиты без состояния: `RandomDataUtils` — случайные username/password; сюда же будущие генераторы (описания фото и т.п.) |
| `ui` | `page` — Page Objects; `component` — общие части, включая SidebarComponent и Snackbar, enum Notification и PeopleAction |
| `test` | сценарии регистрации и входа в `auth`; изменения профиля в `profile`; атомарные действия дружбы и проверки вкладок в `people` |

Правила: в `jupiter` нет SQL и локаторов; в `data` нет JUnit; `session` не зависит от JUnit или `jupiter` и не содержит SQL; в `test` нет локаторов и SQL. `ThreadLocal` для состояния теста не используется — состояние живёт в Store расширения. Фикстуры не передаются в параметры теста; тест получает их records.

## GraphQL-стабы

`@UiTest` подключает `GqlStubsExtension`. Единственный параметр `GqlStubs` получает объект основного BrowserContext, общего с параметром `Page`. Несколько основных `Page` или `GqlStubs` в одном тестовом методе приводят к ошибке конфигурации. Store расширения владеет объектом и вызывает его `close()` после сценария.

`stubs.add(operation)` регистрирует `GqlOperation` для адреса GraphQL API. Обработчик должен вызвать `route.fallback()`, если запрос не относится к его операции, чтобы дать возможность обработки другим стабам. `close()` снимает только обработчики этого объекта, очищает список и не закрывает BrowserContext.

Для дополнительной сессии укажи `@Session(useStubs = true)`: `GuestSession.stubs()` и `UserSession.stubs()` возвращают `Optional` со своим объектом для контекста сессии. По умолчанию `useStubs = false` и Optional пуст. Объект не связан со стабами основного контекста и создаётся независимо от наличия основного параметра `GqlStubs`.

Сессионные стабы хранятся в Store `SessionExtension`: фикстура сессии регистрируется первой, затем её стабы, затем вызывается `create()`. Store закрывает ресурсы в обратном порядке, поэтому обработчики снимаются до закрытия контекста, включая ошибки подготовки сессии. Records и фикстуры заимствуют стабы, повторно не закрывают их. Пользователями по-прежнему владеет `UserExtension`.

## Дополнительные браузерные сессии

В классе с `@UiTest` основная пара `Page` / `@User TestUser` работает как прежде. Каждый параметр `@Session` получает отдельный BrowserContext того же Browser, с общими настройками viewport и таймаутов:

```java
@Test
void guestCanOpenLogin(Page page, @Session GuestSession guest) {
    guest.landingPage().clickLogin();
}

@Test
void secondUserCanOpenProfile(Page page, @User TestUser primary,
                             @Session @User(friends = 1) UserSession secondary) {
    secondary.mainPage().clickProfile().checkUsername(secondary.user().username());
}
```

UserExtension создаёт каждого пользователя в beforeEach и хранит UserFixture по индексу параметра. SessionExtension в beforeTestExecution получает пользователя через UserExtension.user(context, index), регистрирует сессионную фикстуру в своём Store до create() и подготавливает страницу. GuestSession содержит открытую LandingPage; UserSession — TestUser и MainPage, полученную после UI-входа. mainPage() возвращает тот же Page Object, без повторного входа или навигации. user() содержит данные подготовленного участника, а не текущее состояние авторизации после logout.

UserSession требует @User, GuestSession не допускает @User. Фикстура сессии закрывает свой контекст и его страницы, UserFixture отдельно освобождает свои записи. Общий Browser и основной контекст не закрываются сессионной фикстурой. В атомарных тестах FriendshipActionsTest актор выполняет одно действие и ждёт уведомление через people.checkThatNotification(Notification.INVITATION_SENT), делегирующий в Snackbar. Затем наблюдатель впервые открывает People: через mainPage().clickPeople() дополнительной сессии либо new PeopleLogin(page).open(user) основной Page. Итоговое состояние проверяется через table().checkThatPeople(...) или checkThatEmpty(), без reload и повторного открытия страницы. Названия действий People хранятся в PeopleAction.

Пять тестов независимо проверяют Add, Accept, Decline и удаление дружбы каждой стороной. Приглашения и дружба для предусловий создаются через @User(outcomeInvitations = 1) и @User(friends = 1); основная Page входит подготовленным партнёром. Большой FriendshipFlowTest заменён этим набором. Во время первой загрузки People показывает индикатор вместо пустого состояния; при обновлении строки кэша сохраняются.

## Агент

Page Objects пишет Codex по skill `rfr-page-objects`; UI исследуется через Playwright MCP.
Настройки MCP находятся в `.codex/config.toml` и `.mcp.json` в корне проекта.

Доказательство корректности теста - запуск gradle таски.
