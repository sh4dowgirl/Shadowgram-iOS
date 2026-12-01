# Shadowgram for Android

Мод Telegram на **Kotlin + Jetpack Compose**, полностью переписанный с iOS-версии Shadowgram.
Никакого Swift/UIKit: только Kotlin, Compose и TDLib как сетевой слой.

> ⚠️ Это неофициальный клиент. Не используйте имя и логотип Telegram, получите свои
> `api_id`/`api_hash` на [my.telegram.org/apps](https://my.telegram.org/apps) и публикуйте
> свой код — этого требуют лицензии.

## Что внутри

| Слой | Где | Что делает |
| --- | --- | --- |
| Сеть | `app/src/main/java/.../td` + `app/src/main/cpp` | TDLib через стабильный C-JSON API: JNI-шим на `dlopen`, клиент с `@extra`-корреляцией запросов |
| Домен | `data/` | `TelegramRepository`: чаты, сообщения, пользователи, auth-машина TDLib |
| Настройки | `data/settings`, `data/archive` | `ShadowgramSettings` в DataStore, аккаунты, локальный архив удалённых сообщений и версий правок |
| UI | `ui/` | Compose-экраны: вход, список чатов, чат, профиль, настройки, Extra Settings и т.д. |

### Возможности мода (порт `ShadowgramSettings.swift`)

* **Сохранять удалённые сообщения** — `updateDeleteMessages` не теряет текст: сообщение остаётся
  в чате с иконкой корзины (архив в `files/shadowgram_archive.json`, лимит 10 000 записей).
* **История правок** — при `updateMessageContent` старая версия текста сохраняется локально
  и открывается из меню сообщения.
* **Ghost-режим** — четыре переключателя: прочтения, «печатает…», онлайн-статус, просмотры историй.
  Прочтения не отправляются вообще (`viewMessages` не вызывается), «печатает…» не уходит,
  статус «онлайн» выключается через опцию TDLib `online`.
* **Авто-реакции** — на новые сообщения выбранных пользователей ставится до 3 реакций
  (`addMessageReaction`), отдельно для личных чатов и для групп/каналов.
* **Приватные чаты** — пометка в списке чатов включает `FLAG_SECURE` для всего окна,
  пока открыт этот чат (Android блокирует захват целиком, а не вырезает строки).
* **Папка с группами**, **сортировка непрочитанных**, **показ ID**, **открытие по ID из поиска**,
  **обход защиты от копирования / одноразовых медиа / пересылка исчезающих медиа**,
  **локальные правки звёзд и подарков**, **безлимитные аккаунты** — переключатели и поведение
  перенесены 1:1 с iOS-версии (8 категорий Extra Settings, те же тексты RU/EN).

### Чего нет (и почему)

* Историй, звёзд, подарков и платежей как экранов — только переключатели, влияющие на будущие экраны.
  Серверные проверки (`unlockExtraFolders`, `unlockChatTranslation`) обойти нельзя, это честно
  написано в футерах настроек.
* Уведомлений, звонков, секретных чатов в UI, отправки файлов кроме фото. Архитектура готова:
  новые методы `TelegramRepository` + экраны не ломают остальное.
* `bypassCopyProtection` ослабляет только клиентские ограничения; если сервер запретил
  пересылку контента, TDLib вернёт ошибку.

## Сборка

### Способ 0 (самый простой): готовый APK из GitHub Actions

Ничего устанавливать не нужно — APK собирается в облаке:

1. Готовый файл лежит в [Releases](https://github.com/DranikTT/Shadowgram-Android/releases/tag/apk-latest)
   как `shadowgram-arm64-v8a-debug.apk` (плюс копия в артефактах последней сборки).
   Сборка запускается автоматически на каждый push в ветку `arena/**`, а кнопка
   **Run workflow** в [Actions → Build APK](https://github.com/DranikTT/Shadowgram-Android/actions/workflows/build-apk.yml)
   появится после мержа ветки в `master` — GitHub показывает ручной запуск только для ветки по умолчанию.
2. Скачать на телефон и открыть — Android предложит установить (разрешить установку
   из неизвестных источников для браузера).

Workflow делает четыре шага: проверка компиляции Kotlin → сборка TDLib (OpenSSL + tdjson)
→ упаковка и проверка APK → публикация в Releases. Логи каждой сборки лежат в `.ci/` этой ветки, поэтому ошибки
видны без доступа к веб-интерфейсу Actions.

### 1. Требования (локальная сборка)

* Android Studio Ladybug+ / JDK 17 / Android SDK 35 / NDK r27 (нужен для JNI-шима)
* CMake 3.22+
* ~40 ГБ диска и время на сборку TDLib

### 2. Собрать TDLib

```bash
ANDROID_NDK=$HOME/Android/Sdk/ndk/27.0.12077973 ./scripts/build-tdlib.sh arm64-v8a
```

Скрипт собирает OpenSSL для Android, затем клонирует TDLib на закреплённый коммит
`b29c8c09a51ca05c7e74b075be5a275c597a0e32`, генерирует исходники нативной сборкой,
собирает `tdjson` и кладёт
`libtdjson.so` + `libc++_shared.so` в `app/src/main/jniLibs/<abi>/`.
Без них APK соберётся и запустится, но покажет экран «TDLib не собрана» —
так сборка проекта не зависит от многочасовой компиляции библиотеки.

### 3. Прописать api_id / api_hash

В `local.properties` (файл в `.gitignore`):

```properties
td.api_id=1234567
td.api_hash=0123456789abcdef0123456789abcdef
```

Или ввести их в самом приложении на первом экране — они сохранятся в DataStore.
Значения из `local.properties` имеют приоритет.

### 4. Собрать приложение

```bash
./gradlew assembleDebug
# или просто открыть проект в Android Studio
```

Wrapper уже лежит в репозитории (`gradle-wrapper.jar` 8.11.1), поэтому достаточно
`./gradlew assembleDebug` — Gradle сам скачает дистрибутив.

## Архитектура в двух словах

```
MainActivity → ShadowgramTheme → AppRoot (навигация)
                                  ├── TDLib отсутствует → экран сборки
                                  ├── нет api_id/api_hash → SetupScreen
                                  ├── auth ≠ Ready → AuthScreen (телефон/код/пароль)
                                  └── NavHost: chats, chat, settings, extra, ghost,
                                               autoReactions, accounts, profile, edits
```

`AppGraph` — ручной DI-контейнер: DataStore, настройки, аккаунты, архив и **одна** живая
TDLib-сессия на активный аккаунт. Переключение аккаунта закрывает клиент и открывает
следующий с его собственной базой (`files/tdlib/account-<id>/`).

`TelegramRepository` — единственное место, которое знает про TDLib:
принимает `@type`-апдейты, мапит JSON в модели (`TdMapper`) и применяет настройки мода
до того, как данные попадут в UI.

## Полезные файлы

* `app/src/main/cpp/tdjson_jni.cpp` — JNI-шим к `td_json_client_*`
* `app/src/main/java/com/draniktt/shadowgram/td/TdClient.kt` — клиент, `@extra`, приём апдейтов
* `app/src/main/java/com/draniktt/shadowgram/data/TelegramRepository.kt` — вся бизнес-логика
* `app/src/main/java/com/draniktt/shadowgram/data/settings/ShadowgramSettings.kt` — модель настроек
* `app/src/main/java/com/draniktt/shadowgram/ui/Strings.kt` — тексты RU/EN (порт `ShadowgramStrings.swift`)
