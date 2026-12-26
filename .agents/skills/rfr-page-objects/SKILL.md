---
name: rfr-page-objects
description: Создаёт и меняет Page Objects и компоненты UI Rangiffler на Playwright Java в rfr-e2e (пакеты ui/page и ui/component). Применять к страницам, локаторам, действиям и проверкам UI. Фикстуры, SQL и JUnit extensions — вне ответственности страниц.
---

# Page Objects Rangiffler

Страницы — `rfr-e2e/src/test/java/io/student/rangiffler/ui/page`, общие части — `ui/component`, адреса — `config/TestConfig`.
Доступные имена и роли элементов подтверждай в браузере через Playwright MCP (`http://localhost:3001`), не угадывай по исходникам фронта.

## Контракт

1. Класс `final`, поля `private final`: `Page`, `Locator`, компоненты. Исключение — `public static final String URL` с базой из `TestConfig`; он есть у каждой страницы, даже если на неё попадают только переходом.
2. Конструктор принимает только `Page` и только присваивает поля: без переходов, кликов, проверок, ожиданий и SQL.
3. Композиция вместо наследования: общие части (`CredentialsForm`, `HeaderComponent`) — компоненты с тем же `Page`, базовых классов нет.
4. Каждый публичный метод страницы и компонента — с `@Step`, и каждый параметр попадает в текст шага: `@Step("Заполнить форму входа: {username} / {password}")`.
5. Переход возвращает объект следующей страницы, действие и проверка на текущей — `this`.
6. Одно бизнес-действие — один метод, имя которого называет форму: `fillLoginForm(username, password)`, `fillRegistrationForm(...)`. Без безликих `fillForm`/`fill`/`submit` и цепочек `fillUsername().fillPassword()`; отдельный метод на поле — только если тесту нужно именно поле (валидация).
7. Действие отдельно от проверки: `fill…`/`click…` ничего не проверяют; `checkThat…` только проверяют и ничего не кликают. Для всех UI-проверок разрешены исключительно Playwright web-first assertions: `PlaywrightAssertions.assertThat(locator)` и `PlaywrightAssertions.assertThat(page)`. Если метод выполняет больше одного ассерта, объедини их через `org.junit.jupiter.api.Assertions.assertAll`, передавая каждую проверку отдельным `Executable`. Это единственное исключение для JUnit Assertions в Page Objects и UI-компонентах: `assertAll` только группирует Playwright web-first assertions. Остальные JUnit Assertions, Hamcrest, AssertJ и Java `assert` запрещены. Не проверяй снимки состояния через `locator.isVisible()`, `textContent()` и подобные методы вместо web-first assertions; без ручных ожиданий.
8. Без `checkThatOpened`, `checkPageLoaded`, `isLoaded`, `waitUntilLoaded`: `click`/`fill` ждут элемент, web-first assertions ждут состояние. URL и видимость страницы проверяем, только когда переход и есть предмет теста.
9. Локаторы: `getByRole` с точным `name`, `getByLabel`, `getByPlaceholder`, `getByText` с точным совпадением, `getByTestId`. Без `first()`/`nth()`, MUI-классов и XPath; неуникальный элемент сужай родителем: `page.getByRole(AriaRole.BANNER).getByRole(…)`.
10. Проверка не должна быть тавтологией локатора: `assertThat(heading("Travels map")).hasText("Travels map")` ничего не доказывает. Ожидаемое значение приходит из теста (`checkThatUsername(username)`).
11. Вход только через UI; `access_token`/`id_token` в `localStorage` не подставлять (до занятия 13).
12. Без комментариев и Javadoc: смысл передают имена методов и текст `@Step`.
13. MUI Select открывай через `getByRole(COMBOBOX)` с точным именем поля. Для `Location` выбирай `getByRole(OPTION)` с фильтром `setHas(getByRole(IMG))` по точному имени страны: доступное имя option может содержать повтор, например «France France». Страну передаёт тест; не выбирай случайный option или элемент по индексу.
14. Page Objects и компоненты UI не зависят от реализации транспорта и не знают, использует приложение REST, GraphQL или другой способ обмена данными. Запрещены сетевые запросы, перехват и ожидание запросов или ответов (`waitForRequest`, `waitForResponse`, сетевые обработчики и `route`), анализ endpoint'ов, HTTP-методов, статусов, заголовков, тела запроса или ответа и GraphQL `operationName`. Например, `response -> response.url().endsWith("/graphql")` — нарушение. Нельзя скрывать такую зависимость за вспомогательным объектом или переданным predicate/callback. Действия выполняй через UI, ожидания и проверки строй на наблюдаемом состоянии интерфейса средствами Playwright согласно пункту 7, без `sleep`. Проверка URL открытой страницы по пункту 8 допустима: это адрес браузера, а не endpoint транспорта. Если для продолжения сценария в UI нет наблюдаемого признака завершения действия, остановись и обсуди препятствие; не заменяй его ожиданием сети.
15. Карточку или элемент списка выбирай от семантической роли и уникального текста из теста: `page.getByRole(AriaRole.ARTICLE).filter(new Locator.FilterOptions().setHasText(description))`. Кнопки, поля и другие элементы действий ищи только от корня выбранного компонента, не от `Page`. Однозначность корня и вложенных локаторов подтверждай через Playwright MCP на нескольких элементах, в широкой и узкой раскладках. Если совпадений несколько, уточни текст или контекст; `first()` и `nth()` запрещены.

16. Названия действий People храни в `ui/component/PeopleAction`, тексты уведомлений — в `ui/component/Notification`. В тестах используй значения enum без строковых дублей; перевод в текст для локатора выполняет UI-компонент. Уведомления проверяет `Snackbar.checkThatShown(Notification)` через web-first assertions видимости и текста; страница предоставляет свой компонент через `snackbar()`, чтобы проверка относилась к нужной браузерной сессии.

17. Каждый `assertAll` принимает первым аргументом понятное сообщение о падении (`heading`), описывающее бизнес-сущность и нарушенное ожидание, со значимыми ожидаемыми значениями из параметров метода. Общие сообщения без бизнес-контекста недопустимы. Перед рефакторингом согласуй с пользователем таблицу существующих и планируемых `assertAll` с текущими и предлагаемыми сообщениями согласно `rfr-test-review`.

## Проверка результата

Прогон `./gradlew :rfr-e2e:test --tests '<Тест>' --rerun-tasks` — единственное подтверждение. Проход сценария через MCP запуском теста не считается.
В отчёте разделяй: что подтверждено в браузере через MCP, что взято из исходников.
