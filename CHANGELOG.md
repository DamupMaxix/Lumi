# История обновлений Lumi-MOT

Основа: Lumi 1.6.10 (протокол Minecraft Bedrock 1.26.60). Скачать релизы: https://github.com/DamupMaxix/Lumi/releases

## 1.2.2
Расширение API для плагинов: время, эффекты и новые инструменты. Описание с примерами: `docs/PLUGIN_GUIDE.md`, разделы 8-11.
- **Время мира** (`Level`): `setTime(TimeOfDay)`, `addTime`, `freezeTime`, `isTimeStopped`, `getDayPhase`, `isDay`, `isNight`, `setTimeSpeed` и `getTimeSpeed` (ускорять и замедлять сутки), `onTime(...)` (задача, срабатывающая каждый день в нужный момент) с отменой.
- **События времени:** `LevelDayPhaseChangeEvent` (смена фазы дня) и `LevelTimeChangeEvent` (изменение времени: можно отменить или поменять значение). Событие изменения теперь вызывается и из старого `setTime(int)`.
- **Эффекты** (`Entity`): `addEffect(type, ticks, amplifier)` и вариант с `Duration`, `setEffect` (принудительная замена), `getEffectRemainingTicks`, `extendEffect`, `removeBadEffects`, `removeGoodEffects`, `removeEffects(фильтр)`, `hasBadEffect`, `copyEffectsFrom`, `setEffectsPaused` (пауза отсчёта эффектов).
- **Новые классы:** `Effect.builder(...)` (удобное создание эффекта), `EffectPresets` (именованные наборы эффектов), `Cooldowns` (перезарядки), `Ticks` (секунды и тики), `TimeOfDay`, `TimeTrigger`.
- **Планировщик:** `scheduleDelayedTask` и `scheduleRepeatingTask` принимают `Duration`.
- **Проверка:** 11 новых юнит-тестов и 56 проверок на живом сервере (`tools/apitest`) в обычном и параллельном режимах, все проходят. Весь набор тестов проекта (15) проходит.

## 1.2.1
- Исправление: при включённом `parallel-level-ticking` переход сущностей и игроков между мирами (порталы, телепорты, смена измерения) теперь откладывается и выполняется в главном потоке сразу после барьера тика. Раньше такой переход шёл из потока одного мира и менял данные другого мира одновременно, из-за чего в проверке терялись сущности (2972 из 3000 против 3000 из 3000 после исправления). Режим по умолчанию выключен, на работу без него исправление не влияет.
- Новый API для плагинов: `Server#isParallelLevelTickPhase()` и `Server#deferCrossLevel(...)`.
- Тест на перелёты между мирами добавлен в `tools/bench` (`TP=true MOB=Husk`).
- В релиз включены `docs/ROADMAP.md`, `docs/PLUGIN_GUIDE.md` и этот список обновлений.

## 1.2.0
- Нагрузочный замер времени тика: плагин и скрипт в `tools/bench`.
- Точный счётчик времени тика в ядре: `Server#getLastTickNanos()`.
- Результат замера: параллельный тик миров сократил среднее время тика с 7.16 до 3.02 мс (примерно в 2.4 раза) на синтетической нагрузке, подробности в `tools/bench/README.md`.
- Документация в репозитории: ТЗ и дорожная карта (`docs/ROADMAP.md`), гайд по плагинам на русском (`docs/PLUGIN_GUIDE.md`).

## 1.1.0 (первый релиз форка)
- Параллельный тик миров (экспериментально, выключен по умолчанию): `performance.parallel-level-ticking: true` в `settings.yml`.
- Проект переименован в Lumi-MOT: имя jar, README, workflow.
- Автоматические релизы: каждый пуш в `stable` собирает jar и публикует его в Releases.
