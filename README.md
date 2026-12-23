<p align="center">
  <img src="docs/banner.svg" alt="Yologram" width="100%">
</p>

<p align="center">Telegram с режимом призрака: видно удалённое, не видно, что ты прочитал</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-7+-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 7+">
  <a href="https://github.com/DrKLO/Telegram"><img src="https://img.shields.io/badge/основа-Telegram_13.4.6-6750A4?style=for-the-badge" alt="основа: Telegram 13.4.6"></a>
  <img src="https://img.shields.io/badge/лицензия-GPL--2.0-4F378B?style=for-the-badge" alt="лицензия: GPL-2.0">
</p>

<p align="center"><a href="https://yologram.pyfold.org"><b>Скачать</b></a> · <a href="https://yolo.pyfold.org">Все приложения Yolo</a></p>

## Скриншоты

<p align="center">
  <img src="docs/screens/chats.jpg" width="23%" alt="Чаты">
  <img src="docs/screens/yologram.jpg" width="23%" alt="Настройки Yologram">
  <img src="docs/screens/settings.jpg" width="23%" alt="Настройки">
  <img src="docs/screens/profile.jpg" width="23%" alt="Профиль">
</p>

## Возможности

- Material You: цвет темы, плотность, скругление, AMOLED
- Режим призрака: без отметок о прочтении, набора текста и статуса «в сети»
- Сохранение удалённых сообщений, истории правок и исчезающих фото
- Мысли, баннер профиля, обои главного экрана
- Цвет темы из обоев телефона (Android 12+), живой предпросмотр оформления
- Плагины на Python и каталог плагинов, перенос настроек файлом
- WebSocket-прокси, очистка ссылок, экспорт чата
- Скрытие текста в уведомлениях
- Шесть значков приложения, пружинящие анимации, звонки и панель ввода в стиле Material You
- До 16 аккаунтов, без рекламы, быстрые загрузки

Настройки: **Настройки → Yologram**.

## Что уходит на сервер Yologram

Значок, баннер и мысль видны другим через сервер Yologram, поэтому он знает Telegram ID тех, кто ими пользуется. Если значок выключен, а баннера и мысли нет, приложение свой ID не отправляет. Чтобы узнать, есть ли Yologram у собеседника, приложение отправляет только три первых знака хеша его ID и ищет совпадение на телефоне; профиль запрашивается, только если собеседник сам чем-то поделился.

Чужой профиль занять нельзя: владелец подтверждает его в боте Yologram.

## Диагностика

Приложение отправляет на сервер Yologram анонимные отчёты об ошибках и статистику: случайный идентификатор установки, версию, модель устройства, включённые функции и стек ошибки. В отчётах нет идентификаторов Telegram, номеров, имён пользователей и содержимого чатов. Отключается в настройках Yologram.

## Значки

Значки интерфейса — Material Symbols Rounded (вес 500) от Google, лицензия Apache 2.0.

## Лицензия

GPL v2. Основан на [Telegram для Android](https://github.com/DrKLO/Telegram), неофициальный клиент.
