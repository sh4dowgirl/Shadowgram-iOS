package com.draniktt.shadowgram.ui

import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

/**
 * Texts of the app: Russian for a Russian interface, English otherwise — the same
 * rule the iOS mod uses. Keeping them in Kotlin (instead of hundreds of XML keys)
 * mirrors `ShadowgramStrings.swift` and makes the two apps easy to compare.
 */
class Strings(private val russian: Boolean) {

    private fun t(ru: String, en: String): String = if (russian) ru else en

    // region start / setup

    val appName: String get() = "Shadowgram"
    val setupTitle: String get() = t("Настройка", "Setup")
    val setupBody: String get() = t(
        "Для входа нужны api_id и api_hash вашего приложения Telegram. Их выдают на my.telegram.org/apps. Значения хранятся только на этом устройстве.",
        "Signing in needs the api_id and api_hash of your Telegram application. Get them at my.telegram.org/apps. They are stored on this device only.",
    )
    val apiIdLabel: String get() = "api_id"
    val apiHashLabel: String get() = "api_hash"
    val save: String get() = t("Сохранить", "Save")
    val tdlibMissingTitle: String get() = t("TDLib не собрана", "TDLib is not built")
    val tdlibMissingBody: String get() = t(
        "Приложение не нашло libtdjson.so. Соберите TDLib скриптом scripts/build-tdlib.sh и положите .so в app/src/main/jniLibs/<abi>/, затем пересоберите APK.",
        "libtdjson.so was not found. Build TDLib with scripts/build-tdlib.sh, copy the .so files into app/src/main/jniLibs/<abi>/ and rebuild the APK.",
    )
    val invalidCredentials: String get() = t("api_id должен быть числом", "api_id must be a number")

    // endregion

    // region authorization

    val phoneTitle: String get() = t("Ваш номер телефона", "Your phone number")
    val phoneHint: String get() = t("+7 999 123-45-67", "+1 555 123-4567")
    val continueLabel: String get() = t("Продолжить", "Continue")
    val codeTitle: String get() = t("Введите код", "Enter the code")
    val codeHint: String get() = t("Код из Telegram", "Code from Telegram")
    val passwordTitle: String get() = t("Пароль", "Password")
    val passwordHint: String get() = t("Пароль двухэтапной проверки", "Two-step verification password")
    val hintLabel: String get() = t("Подсказка", "Hint")
    val signIn: String get() = t("Войти", "Sign in")
    val logOut: String get() = t("Выйти из аккаунта", "Log out")
    val codeSentTo: String get() = t("Код отправлен на номер", "Code sent to")
    val connectionConnecting: String get() = t("Подключение…", "Connecting…")
    val connectionOnline: String get() = t("В сети", "Online")
    val connectionUpdating: String get() = t("Обновление…", "Updating…")
    val connectionOffline: String get() = t("Нет сети", "Offline")

    // endregion

    // region chats

    val chats: String get() = t("Чаты", "Chats")
    val search: String get() = t("Поиск", "Search")
    val searchHint: String get() = t("Поиск", "Search")
    val noChats: String get() = t("Пока нет чатов", "No chats yet")
    val savedMessages: String get() = t("Избранное", "Saved Messages")
    val archived: String get() = t("Архив", "Archive")
    val allChats: String get() = t("Все чаты", "All chats")
    val groupsFolderTitle: String get() = t("Группы", "Groups")
    val you: String get() = t("Вы", "You")
    val deletedMessage: String get() = t("Удалённое сообщение", "Deleted message")
    val photoLabel: String get() = t("Фото", "Photo")
    val videoLabel: String get() = t("Видео", "Video")
    val voiceLabel: String get() = t("Голосовое сообщение", "Voice message")
    val videoNoteLabel: String get() = t("Видеосообщение", "Video message")
    val documentLabel: String get() = t("Файл", "File")
    val stickerLabel: String get() = t("Стикер", "Sticker")
    val locationLabel: String get() = t("Геопозиция", "Location")
    val contactLabel: String get() = t("Контакт", "Contact")
    val pollLabel: String get() = t("Опрос", "Poll")
    val viewOncePhoto: String get() = t("Одноразовое фото", "View-once photo")
    val viewOnceVideo: String get() = t("Одноразовое видео", "View-once video")
    val serviceMessage: String get() = t("Служебное сообщение", "Service message")

    // endregion

    // region chat

    val sendMessageHint: String get() = t("Сообщение", "Message")
    val copy: String get() = t("Копировать", "Copy")
    val copied: String get() = t("Скопировано", "Copied")
    val forward: String get() = t("Переслать", "Forward")
    val delete: String get() = t("Удалить", "Delete")
    val cancel: String get() = t("Отмена", "Cancel")
    val close: String get() = t("Закрыть", "Close")
    val editHistory: String get() = t("История правок", "Edit History")
    val deletedLabel: String get() = t("Удалено", "Deleted")
    val deletedByOther: String get() = t("Сообщение удалено собеседником", "Deleted by the other side")
    val edited: String get() = t("изменено", "edited")
    val markPrivate: String get() = t("Сделать приватным", "Mark as Private")
    val unmarkPrivate: String get() = t("Убрать из приватных", "Remove from Private")
    val privateChat: String get() = t("Приватный чат", "Private chat")
    val privateChatFooter: String get() = t(
        "Содержимое этого чата нельзя снять на скриншот или записать на экран.",
        "This chat's content cannot be captured on screenshots or screen recordings.",
    )
    val profile: String get() = t("Профиль", "Profile")
    val forwardTo: String get() = t("Куда переслать", "Forward to")
    val attachPhoto: String get() = t("Отправить фото", "Send photo")
    val loading: String get() = t("Загрузка…", "Loading…")
    val retry: String get() = t("Повторить", "Retry")
    val allowedByShadowgram: String get() = t("Разрешено Shadowgram", "Allowed by Shadowgram")
    val copyProtected: String get() = t(
        "Копирование и пересылка запрещены в этом чате",
        "Copying and forwarding are not allowed in this chat",
    )

    val lastSeenRecently: String get() = t("Был(а) в сети недавно", "Last seen recently")
    val lastSeenWeek: String get() = t("Был(а) в сети на этой неделе", "Last seen within a week")
    val lastSeenMonth: String get() = t("Был(а) в сети в этом месяце", "Last seen within a month")

    fun typing(name: String): String = t("$name печатает…", "$name is typing…")
    fun sendingPhoto(name: String): String = t("$name отправляет фото…", "$name is sending a photo…")
    fun recordingVoice(name: String): String = t("$name записывает голосовое…", "$name is recording a voice message…")
    fun members(count: Int): String = t("$count участников", "$count members")
    fun subscribers(count: Int): String = t("$count подписчиков", "$count subscribers")

    fun lastSeenAt(timestamp: Int): String {
        val formatted = TimeFormat.lastSeen(timestamp, russian)
        return t("Был(а) в сети $formatted", "Last seen $formatted")
    }

    // endregion

    // region settings

    val settings: String get() = t("Настройки", "Settings")
    val extraSettingsTitle: String get() = "Extra Settings"
    val extraSettingsFooter: String get() = t(
        "Все настройки хранятся только на этом устройстве.",
        "All settings are stored on this device only.",
    )
    val accounts: String get() = t("Аккаунты", "Accounts")
    val addAccount: String get() = t("Добавить аккаунт", "Add account")
    val deleteAccount: String get() = t("Удалить аккаунт", "Delete account")
    val unlimitedAccountsNeeded: String get() = t(
        "Чтобы добавить второй аккаунт, включите «Без лимита аккаунтов» в Extra Settings → Premium и аккаунты.",
        "Turn on \"Unlimited Accounts\" in Extra Settings → Premium & Accounts to add a second account.",
    )
    val activeAccount: String get() = t("Активный", "Active")
    val version: String get() = t("Версия", "Version")
    val phoneNumber: String get() = t("Номер телефона", "Phone number")
    val usernameLabel: String get() = t("Юзернейм", "Username")
    val numericId: String get() = t("ID", "ID")
    val appearance: String get() = t("Оформление", "Appearance")
    val darkThemeToggle: String get() = t("Тёмная тема", "Dark theme")
    val systemThemeToggle: String get() = t("Как в системе", "Follow system")

    // endregion

    // region extra settings categories

    fun extraSettingsCategoryTitle(key: String): String = when (key) {
        "privacy" -> t("Конфиденциальность", "Privacy")
        "messages" -> t("Сообщения", "Messages")
        "restrictions" -> t("Обход ограничений", "Bypass Restrictions")
        "chatList" -> t("Список чатов", "Chat List")
        "media" -> t("Медиа", "Media")
        "interface" -> t("Интерфейс", "Interface")
        "localEdits" -> t("Локальные правки", "Local Edits")
        else -> t("Premium и аккаунты", "Premium & Accounts")
    }

    val messagesHeader: String get() = t("СООБЩЕНИЯ", "MESSAGES")
    val saveDeletedMessages: String get() = t("Сохранять удалённые сообщения", "Save Deleted Messages")
    val saveDeletedMessagesFooter: String get() = t(
        "Сообщения, которые удалил собеседник, остаются в чате со значком корзины. Медиа сохраняются, только если успели загрузиться. Секретные чаты не затрагиваются.",
        "Messages deleted by others stay in the chat, marked with a trash icon. Media is kept only if it was already downloaded. Secret chats are not affected.",
    )
    val accountsHeader: String get() = t("АККАУНТЫ", "ACCOUNTS")
    val unlimitedAccounts: String get() = t("Без лимита аккаунтов", "Unlimited Accounts")
    val unlimitedAccountsFooter: String get() = t(
        "Можно добавить сколько угодно аккаунтов, с Telegram Premium и без.",
        "Add any number of accounts, with or without Telegram Premium.",
    )
    val ghostModeHeader: String get() = t("GHOST-РЕЖИМ", "GHOST MODE")
    val ghostMode: String get() = t("Ghost-режим", "Ghost Mode")
    val ghostModeSwitchFooter: String get() = t(
        "Вкл — вы не отправляете прочтения, «печатает…» и онлайн-статус. Нажмите строку, чтобы выбрать, что скрывать.",
        "On — no read receipts, no \"typing…\" and no online status are sent. Tap the row to choose what to hide.",
    )
    val sendReadReceipts: String get() = t("Прочтение сообщений", "Read Receipts")
    val sendTyping: String get() = t("«Печатает…»", "\"Typing…\"")
    val sendOnlineStatus: String get() = t("Онлайн-статус", "Online Status")
    val sendStoryViews: String get() = t("Отправка просмотра историй", "Story Views")
    val ghostModeFooter: String get() = t(
        "Выключенный пункт ничего не отправляет собеседникам. Без прочтения чаты отмечаются прочитанными только на этом устройстве. Без онлайн-статуса вы видны оффлайн, но отправка сообщения всё равно обновляет время последнего визита.",
        "A switched-off item sends nothing to others. Without read receipts, chats are marked read on this device only. Without online status you appear offline, but sending a message still updates your last seen time.",
    )
    val on: String get() = t("Вкл", "On")
    val off: String get() = t("Выкл", "Off")
    val groupsFolderHeader: String get() = t("ПАПКА С ГРУППАМИ", "GROUPS FOLDER")
    val groupsFolder: String get() = t("Папка с группами", "Groups Folder")
    val groupsFolderMinMembersHeader: String get() = t("МИНИМУМ УЧАСТНИКОВ", "MINIMUM MEMBERS")
    val groupsFolderFooter: String get() = t(
        "Группы, в которых не меньше указанного числа участников, убираются из «Все чаты» в папку под архивом. Число участников супергрупп загружается в фоне, поэтому они появляются в папке постепенно.",
        "Groups with at least this many members leave All Chats for a folder under the archive. Supergroup member counts load in the background, so they move into the folder gradually.",
    )
    val interfaceHeader: String get() = t("ИНТЕРФЕЙС", "INTERFACE")
    val showPeerIds: String get() = t("Показывать ID пользователей", "Show User IDs")
    val showPeerIdsFooter: String get() = t(
        "Числовой ID появится в профилях пользователей, групп и каналов. По нажатию копируется.",
        "A numeric ID shows up in user, group and channel profiles. Tap it to copy.",
    )
    val openByPeerId: String get() = t("Открывать по ID из поиска", "Open by ID from Search")
    val openByPeerIdFooter: String get() = t(
        "Если в поиск ввести число, Shadowgram попробует открыть пользователя или чат с этим ID.",
        "If you type a number into search, Shadowgram tries to open the user or chat with this ID.",
    )
    val disableCameraSwipe: String get() = t("Отключить камеру слева по свайпу", "Disable left swipe camera")
    val disableCameraSwipeFooter: String get() = t(
        "В Android-версии свайпа в камеру нет, переключатель оставлен для совместимости с iOS-настройками.",
        "The Android version has no swipe-to-camera gesture; the switch exists to match the iOS settings.",
    )
    val messagesExtraHeader: String get() = t("СООБЩЕНИЯ", "MESSAGES")
    val keepEditHistory: String get() = t("Сохранять историю правок", "Keep Edit History")
    val keepEditHistoryFooter: String get() = t(
        "У отредактированных собеседником сообщений появится пункт «История правок» в меню по долгому нажатию.",
        "Edited messages gain an \"Edit History\" item in the long-press menu, with earlier versions kept on this device.",
    )
    val privacyHeader: String get() = t("ПРИВАТНОСТЬ И ОГРАНИЧЕНИЯ", "PRIVACY & RESTRICTIONS")
    val showExactLastSeen: String get() = t("Точное время в сети", "Exact Last Seen")
    val showExactLastSeenFooter: String get() = t(
        "Показывает точное время последнего визита, если Telegram его передал. Скрытое в настройках приватности время сервер не отдаёт.",
        "Shows the exact last seen time when Telegram provides it. Time hidden in privacy settings is not sent by the server.",
    )
    val bypassCopyProtection: String get() = t("Снять защиту от копирования", "Bypass Copy Protection")
    val bypassCopyProtectionFooter: String get() = t(
        "Разрешает пересылку, копирование текста и скриншоты в чатах с защитой контента.",
        "Allows forwarding, text copying and screenshots in chats with content protection.",
    )
    val bypassViewOnce: String get() = t("Одноразовые медиа без ограничений", "Unlimited View-Once Media")
    val bypassViewOnceFooter: String get() = t(
        "Одноразовые фото и видео можно открывать сколько угодно раз. Отправитель не получит уведомления о просмотре.",
        "View-once photos and videos can be opened unlimited times. The sender is not notified.",
    )
    val captureHeader: String get() = t(
        "СКРЫВАТЬ НА СКРИНШОТАХ И ЗАПИСИ ЭКРАНА",
        "HIDE ON SCREENSHOTS AND SCREEN RECORDING",
    )
    val hidePhoneOnCapture: String get() = t("Номер телефона", "Phone Number")
    val hideEmailOnCapture: String get() = t("Электронная почта", "Email")
    val hideIdOnCapture: String get() = t("ID", "ID")
    val hideUsernameOnCapture: String get() = t("Юзернейм (@тег)", "Username (@tag)")
    val captureFooter: String get() = t(
        "Android не умеет вырезать отдельные строки из скриншота, поэтому при включённом пункте приложение целиком закрывает захват экрана: скриншоты и запись становятся чёрными.",
        "Android cannot blank single lines in a screenshot, so with any of these on the whole app blocks screen capture: screenshots and recordings come out black.",
    )
    val markChatPrivate: String get() = t("Сделать приватным", "Mark as Private")
    val openChat: String get() = t("Открыть чат", "Open chat")
    val autoReaction: String get() = t("Авто-реакция", "Auto Reaction")
    val autoReactionOff: String get() = t("Выкл", "Off")
    val autoReactionUsersHeader: String get() = t("ПОЛЬЗОВАТЕЛИ", "USERS")
    val autoReactionAddUser: String get() = t("Добавить пользователя", "Add User")
    val autoReactionSelectUser: String get() = t("Выберите пользователя или канал", "Select User or Channel")
    val autoReactionFooter: String get() = t(
        "На каждое новое сообщение от этих пользователей Shadowgram сам поставит выбранные реакции: в личном чате всегда, в группах и каналах — если включён переключатель «В группах». Одного и того же пользователя можно добавить до 3 раз.",
        "Shadowgram puts the chosen reactions on every new message from these users: always in a private chat, and in groups/channels if In Groups is on. The same user can be added up to 3 times.",
    )
    val autoReactionInGroups: String get() = t("В группах и каналах", "In Groups and Channels")
    val groupsFolderPlacementHeader: String get() = t("ГДЕ ПОКАЗЫВАТЬ ПАПКУ", "WHERE TO SHOW THE FOLDER")
    val groupsFolderPlacementArchive: String get() = t("Рядом с архивом", "Next to the Archive")
    val groupsFolderPlacementTab: String get() = t("Отдельная вкладка", "Separate Tab")
    val roundVideoCameraHeader: String get() = t("ВИДЕОСООБЩЕНИЯ СНИМАТЬ НА", "RECORD VIDEO MESSAGES WITH")
    val roundVideoCameraFront: String get() = t("Фронтальную камеру", "Front Camera")
    val roundVideoCameraBack: String get() = t("Основную камеру", "Back Camera")
    val mediaHeader: String get() = t("МЕДИА", "MEDIA")
    val pictureInPictureOnBackground: String get() = t(
        "Картинка в картинке при сворачивании",
        "Picture in Picture on Leaving",
    )
    val pictureInPictureOnBackgroundFooter: String get() = t(
        "Видео продолжает играть в окне поверх других приложений, когда вы сворачиваете Shadowgram.",
        "A playing video keeps playing in a floating window over other apps when you leave Shadowgram.",
    )
    val peerIdsHeader: String get() = t("ID ПОЛЬЗОВАТЕЛЕЙ И ЧАТОВ", "USER AND CHAT IDS")
    val localEditsStarsHeader: String get() = t("ЗВЁЗДЫ", "STARS")
    val localEditsGiftsHeader: String get() = t("ПОДАРКИ", "GIFTS")
    val starsEditing: String get() = t("Редактирование звёзд", "Stars Editing")
    val starsEditingFooter: String get() = t(
        "На экране звёзд появляется карандаш: им можно поменять показываемый баланс. Настоящий баланс не затрагивается.",
        "A pencil appears on the Stars screen to change the balance shown. The real balance is untouched.",
    )
    val giftEditing: String get() = t("Редактирование подарков", "Gift Editing")
    val giftEditingFooter: String get() = t(
        "Показывает кнопки правки подарков в профилях. Изменения видны только на этом устройстве.",
        "Shows gift editing buttons on profiles. The changes are visible on this device only.",
    )
    val premiumUnlocksHeader: String get() = t("ФУНКЦИИ PREMIUM", "PREMIUM FEATURES")
    val unlockStoryTools: String get() = t("Сохранение и HD-качество историй", "Save Stories and HD Quality")
    val unlockMediaSaving: String get() = t("Сохранение видео в оригинале", "Save Videos in Original Quality")
    val unlockChatTranslation: String get() = t("Перевод всего чата", "Translate Entire Chats")
    val hideAds: String get() = t("Скрыть рекламу", "Hide Ads")
    val unlockExtraFolders: String get() = t("Папки сверх лимита", "Folders Over the Limit")
    val premiumUnlocksFooter: String get() = t(
        "Открывает функции Telegram Premium, которые работают на устройстве. Серверные проверки это не обходит.",
        "Unlocks Telegram Premium features that work on the device. Server-side checks are not bypassed.",
    )
    val messagesDeletedEditedHeader: String get() = t("УДАЛЁННЫЕ И ИЗМЕНЁННЫЕ", "DELETED AND EDITED")
    val messagesSendingHeader: String get() = t("ОТПРАВКА", "SENDING")
    val messageBlockedUsers: String get() = t("Писать заблокированным", "Message Blocked Users")
    val messageBlockedUsersFooter: String get() = t(
        "В чате с заблокированным пользователем остаётся поле ввода, и сообщения можно отправлять, не снимая блокировку.",
        "In a chat with a blocked user the input stays, so messages can be sent without unblocking.",
    )
    val restrictionsProtectedHeader: String get() = t("ЗАЩИЩЁННЫЕ ЧАТЫ", "PROTECTED CHATS")
    val restrictionsSelfDestructingHeader: String get() = t("ИСЧЕЗАЮЩИЕ МЕДИА", "SELF-DESTRUCTING MEDIA")
    val forwardSelfDestructingMedia: String get() = t("Пересылка исчезающих медиа", "Forward Self-Destructing Media")
    val forwardSelfDestructingMediaFooter: String get() = t(
        "В просмотре исчезающего фото или видео появляется кнопка, которая пересылает его как обычное медиа.",
        "While viewing a self-destructing photo or video, a button forwards it as regular media.",
    )
    val chatListSortHeader: String get() = t("Сортировка списка чатов", "Chat List Sorting")
    val chatListUnreadSort: String get() = t("Сортировка непрочитанных", "Unread Sorting")
    val chatListUnreadSortFooter: String get() = t(
        "Добавляет кнопку сортировки в шапку списка чатов: непрочитанные можно показывать сначала новые или сначала старые.",
        "Adds a sort button to the chat list header to show unread chats newest or oldest first.",
    )
    val chatListSortNewestFirst: String get() = t("Сначала новые", "Newest First")
    val chatListSortOldestFirst: String get() = t("Сначала старые", "Oldest First")

    fun memberCountLabel(value: Int): String = when {
        value >= 1000 && value % 1000 == 0 -> "${value / 1000}K"
        value >= 1000 -> String.format(Locale.US, "%.1fK", value / 1000.0)
        else -> value.toString()
    }

    // endregion

    // region edit history

    val editHistoryCurrent: String get() = t("СЕЙЧАС", "CURRENT")
    val editHistoryEarlier: String get() = t("ПРЕДЫДУЩИЕ ВЕРСИИ", "EARLIER VERSIONS")
    val editHistoryCurrentVersion: String get() = t("Текущая версия", "Current version")
    val editHistoryVersion: String get() = t("Версия", "Version")
    val editHistoryEmptyText: String get() = t("Без текста", "No text")

    // endregion

    val errorPrefix: String get() = t("Ошибка", "Error")
    val unsupportedContent: String get() = t("Неподдерживаемое сообщение", "Unsupported message")

    fun deletedMessagesKept(count: Int): String =
        t("Сохранено удалённых сообщений: $count", "Kept deleted messages: $count")
}

val LocalStrings = staticCompositionLocalOf { Strings(false) }

fun stringsFor(locale: Locale = Locale.getDefault()): Strings =
    Strings(locale.language.lowercase(Locale.ROOT).startsWith("ru"))
