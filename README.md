# Appndroid Store

Открыть в Android Studio: File → Open → папка AppndroidStore → Gradle Sync → Run.
Нужны Android Studio Koala+ и JDK 17. minSdk 26. applicationId: com.appndroid.store.

Каталог: App Store (публичный iTunes Search API): витрина страны устройства + США, поэтому видны и приложения, которых нет в местном App Store. Загрузка APK: 12 зеркал F-Droid (Авто выбирает самое быстрое), IzzyOnDroid и Aptoide (только файлы с рангом TRUSTED).
Установка: Shizuku / root (без окна) или обычный установщик Android — выбирается чипом «Установщик».
Все сборки подписаны одним ключом (app/store.keystore).

## Свой APK (Perplexity)
APK весит 141 МБ — в репозиторий GitHub (лимит 100 МБ) его не положить. Приложение просит выбрать файл один раз,
запоминает выбор и ставит из него (через Shizuku/root или обычным установщиком). Внутри файла проверяется имя пакета.

## Отзывы
Публичная RSS-лента App Store: «Новые» / «Полезные», кнопка «Ещё», перевод отзыва на выбранный язык.
