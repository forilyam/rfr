# HW07: перепроверка замечаний к GraphQL-стабам

Перепроверена реализация коммита `b3c4d9d` по [test-reviewer](../../.codex/agents/test-reviewer.md) и [rfr-test-review](../../.agents/skills/rfr-test-review/SKILL.md). Исправления находятся в рабочей копии.

## Проверка каждого замечания

| Замечание | Доказательство до исправления | Решение |
|---|---|---|
| Первая ошибка `unroute()` прерывает очистку остальных обработчиков; список не очищается | В `b3c4d9d`, `GqlStubs.java:53`, вызван `operations.forEach(operation -> context.unroute(...))` без обработки исключений и без `clear()` | Подтверждено кодом. Список переносится в снимок и очищается до обхода; закрытие операции и снятие обработчика выполняются независимыми шагами; ошибки собираются в `suppressed` |
| `GqlStubs.close()` не вызывает `GqlOperation.close()` | Та же строка исходной версии. Проба `closeCannotSkipOperationsOrRepeatFailedCleanup` до исправления получила пустые списки вызовов и ошибок вместо двух закрытых операций и двух ошибок | Подтверждено запуском. Для каждой операции вызывается `close()` перед `unroute()`; повторный вызов владельца не закрывает операции заново |
| Отсутствующий файл оставляет перехваченный запрос незавершённым | В `b3c4d9d`, `StubbedOperation.java:43`, чтение файла выполняется до `fulfill()`, а обработчик `IOException` только выбрасывает исключение. Проба `missingResourceCannotLeaveRequestPending` до исправления не получила событие провала запроса | Подтверждено кодом и запуском. При `IOException` вызывается `abort()`; исходная причина остаётся в `UncheckedIOException`, ошибка отмены добавляется как `suppressed` |

Текущая реализация: [GqlStubs.close()](../src/test/java/io/student/rangiffler/network/GqlStubs.java#L52), [StubbedOperation.accept()](../src/test/java/io/student/rangiffler/network/StubbedOperation.java#L34). Проверки сохранены в [GqlStubsCleanupTest](../src/test/java/io/student/rangiffler/jupiter/probe/GqlStubsCleanupTest.java).

Историческую строку можно проверить из корня репозитория:

```sh
git show b3c4d9d:rfr-e2e/src/test/java/io/student/rangiffler/network/GqlStubs.java
git show b3c4d9d:rfr-e2e/src/test/java/io/student/rangiffler/network/StubbedOperation.java
```

## Неверный вывод и причина

Прежнее объяснение второго замечания — «удержанный запрос остаётся незавершённым до закрытия BrowserContext» — оказалось неверным для проверенного сценария.

`closeCannotLeaveHeldRequestPending` прошёл уже на исходной реализации. Проба дождалась перехвата запроса, вызвала `GqlStubs.close()` и зафиксировала завершение Promise до закрытия контекста и без явного `HeldOperation.release()`. В этом сценарии снимаются все обработчики GraphQL в Chromium. Из отсутствия вызова `operation.close()` нельзя было вывести обязательное зависание запроса.

Проба проверяет завершение Promise как при ответе, так и при сетевой ошибке. Она не доказывает успешный ответ сервера, автоматический `resume()` или такое же поведение при наличии других обработчиков и в других браузерах. Отсутствие вызовов `close()` у операций остаётся отдельным подтверждённым нарушением их жизненного цикла.

## Владение ресурсами

| Ресурс | Получение и владелец | Хранение | Освобождение |
|---|---|---|---|
| Основной `GqlStubs` | `GqlStubsExtension.resolveParameter()` создаёт объект для основного контекста Playwright | Store расширения, ключ `stubs`; обработчики — список операций объекта | Store вызывает `close()`; операция закрывается, затем её исходный обработчик снимается адресным `unroute()` |
| Сессионный `GqlStubs` | `SessionExtension` создаёт объект только при `useStubs = true` | Store расширения, ключ `stubs-<index>`, после сессионной фикстуры и до её `create()` | Обратный порядок закрытия Store снимает стабы перед закрытием сессионного контекста; record и фикстура их только заимствуют |
| Основные Page и BrowserContext | `@UsePlaywright` | Инфраструктура Playwright JUnit | Инфраструктура Playwright; `GqlStubs` контекст не закрывает |
| Дополнительный BrowserContext | `SessionExtension` передаёт контекст сессионной фикстуре | Фикстура в Store | `close()` сессионной фикстуры закрывает контекст и его страницы |

## Подтверждено запуском

До исправления выполнены три проверки в настоящем Chromium из временного каталога вне репозитория. Две упали: закрытие операций не вызывалось, ошибка ресурса не отменяла запрос. Проверка завершения удержанного запроса после снятия всех обработчиков прошла.

Первоначально класс назывался `GqlStubsReviewVerificationTest`; проверки перенесены в `GqlStubsCleanupTest` без изменения их поведения.

После исправления выполнен целевой прогон:

```sh
./gradlew :rfr-e2e:e2e --tests '*GqlStubsCleanupTest' --tests '*GqlStubsExtensionTest' --tests '*GqlStubsIsolationTest' --tests '*PeopleLoaderTest' --tests '*FriendshipActionErrorTest' --tests '*PatchedOperationTest' --tests '*FeedLikesPatchTest' --tests '*MyTravelsMockTest' --console=plain
```

По JUnit XML прошли все 18 проверок, без ошибок и пропусков:

| Класс | Проверок |
|---|---:|
| `GqlStubsCleanupTest` | 3 |
| `GqlStubsExtensionTest` | 4 |
| `GqlStubsIsolationTest` | 2 |
| `PeopleLoaderTest` | 1 |
| `FriendshipActionErrorTest` | 2 |
| `PatchedOperationTest` | 1 |
| `FeedLikesPatchTest` | 1 |
| `MyTravelsMockTest` | 4 |

## По чтению кода

- Исходный `forEach` не продолжает обход после исключения первого `unroute()` и не очищает список операций.
- Исправленный `close()` независимо выполняет закрытие каждой операции и снятие каждого обработчика, очищает список до обхода и сохраняет остальные ошибки как `suppressed`.
- Исправленный обработчик ошибки ресурса пытается отменить запрос, сохраняет `IOException` как причину и не маскирует её ошибкой отмены.

## Не проверено и ограничения

- Исключение самого `BrowserContext.unroute()` не инъецировалось: дефект исходной версии и независимость шагов исправления подтверждены соответствующими строками кода. Проба моделирует ошибки `GqlOperation.close()` и проверяет продолжение очистки, накопление ошибок и повторное закрытие.
- Ошибка самого `route.abort()` не моделировалась; сохранение ошибки отмены как `suppressed` проверено чтением кода.
- Поведение других браузеров и снятие одного обработчика при сохранении остальных этой проверкой завершения запроса не покрыты.
- Исправление чтения ресурса относится к `IOException`; остальные ошибки обработчиков не объявляются проверенными или исправленными.
