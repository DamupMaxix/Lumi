# Гайд по написанию плагинов для Lumi-MOT

Описан реальный API ядра. Структура близка к оригинальному Nukkit, поэтому большинство старых туториалов тоже подойдёт.

## 1. Первый плагин

Плагин это jar-файл с `plugin.yml` в корне и главным классом, наследующим `PluginBase`. Положите jar в папку `plugins/` рядом с ядром.

**plugin.yml**
```yaml
name: HelloLumi
main: com.example.hello.HelloPlugin
version: 1.0.0
api: ["1.6.10"]
author: Ваше имя
description: Мой первый плагин
load: POSTWORLD
commands:
  hello:
    description: Поздороваться
    usage: /hello
    permission: hello.use
permissions:
  hello.use:
    description: Доступ к команде /hello
    default: true
```

Обязательные поля: `name`, `main`, `version`, `api`. Необязательные: `depend`, `softdepend`, `loadbefore` (списки имён плагинов), `load` (`STARTUP` или `POSTWORLD`), `authors`, `website`, `prefix`. Главный класс не может лежать в пакете `cn.nukkit.`.

**Главный класс**
```java
package com.example.hello;

import cn.nukkit.plugin.PluginBase;

public class HelloPlugin extends PluginBase {
    @Override
    public void onLoad() { /* плагин загружен, мир ещё не готов */ }

    @Override
    public void onEnable() { getLogger().info("HelloLumi включён"); }

    @Override
    public void onDisable() { getLogger().info("HelloLumi выключен"); }
}
```

Порядок: `onLoad`, `onEnable`, при остановке `onDisable`.

## 2. События

Класс-слушатель с методами `@EventHandler`. Метод принимает ровно один аргумент, наследующий `Event`.

```java
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.EventPriority;
import cn.nukkit.event.Listener;
import cn.nukkit.event.player.PlayerJoinEvent;

public class JoinListener implements Listener {
    @EventHandler(priority = EventPriority.NORMAL)
    public void onJoin(PlayerJoinEvent event) {
        event.getPlayer().sendMessage("Добро пожаловать на сервер!");
    }
}
```

Регистрация в `onEnable`:
```java
getServer().getEventBus().subscribe(new JoinListener());
```

Старый `getServer().getPluginManager().registerEvents(listener, this)` работает, но помечен устаревшим. Параметр `async = true` в `@EventHandler` разрешает асинхронный запуск там, где шина это поддерживает; из асинхронного обработчика нельзя трогать мир и игроков. Если событие реализует `Cancellable`, отмена: `event.setCancelled(true)`.

Подписка лямбдой через `PluginManager.subscribeEvent(...)` в ядре сейчас помечена устаревшей. Новый API на лямбдах планируется (этап 4).

## 3. Команды

Опишите команду в `plugin.yml` и обработайте в главном классе:
```java
import cn.nukkit.Player;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;

@Override
public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    if (command.getName().equalsIgnoreCase("hello")) {
        if (sender instanceof Player player) {
            player.sendMessage("Привет, " + player.getName() + "!");
        } else {
            sender.sendMessage("Команда только для игроков");
        }
        return true;   // выполнена
    }
    return false;      // показать usage
}
```

`label` приходит в нижнем регистре, `args` остаются как ввёл игрок.

## 4. Задачи и планировщик

```java
// через 5 секунд в главном потоке (20 тиков = 1 секунда)
getServer().getScheduler().scheduleDelayedTask(this, () -> {
    getServer().broadcastMessage("Прошло 5 секунд");
}, 100);

// повторять каждую секунду
getServer().getScheduler().scheduleRepeatingTask(this, () -> {
    // ваш код
}, 20);
```

Тяжёлую работу (база, сеть, файлы) выносите в `scheduleAsyncTask` и возвращайте результат в главный поток. В асинхронной задаче нельзя менять мир, блоки, инвентари и сущности.

## 5. Конфигурация и данные

```java
@Override
public void onEnable() {
    saveDefaultConfig();                 // копирует config.yml из jar
    String greeting = getConfig().getString("greeting", "Привет");
    getConfig().set("counter", 1);
    getConfig().save();
}
```

Папка данных: `getDataFolder()`. Файлы из jar копирует `saveResource("имя.yml")`.

## 6. Сборка (Gradle)

```kotlin
plugins { java }

java { toolchain { languageVersion = JavaLanguageVersion.of(21) } }

repositories {
    mavenCentral()
    maven("https://repo.lumi.su/snapshots")
}

dependencies {
    compileOnly("com.koshakmine:Lumi:1.6.10-SNAPSHOT")
}
```

Ядро подключается как `compileOnly`. У Lumi-MOT пока нет собственного maven-репозитория, поэтому используется API оригинального Lumi 1.6.10 (совместим). Положите jar в `plugins/` и перезапустите сервер.

## 7. Потокобезопасность (особенность Lumi-MOT)

- По умолчанию всё как раньше: события и задачи идут в главном потоке.
- С включённым `performance.parallel-level-ticking` (файл `settings.yml`) события внутри мира вызываются из потока этого мира, миры обрабатываются одновременно.
- Общие коллекции плагина делайте `ConcurrentHashMap`, `AtomicInteger` или защищайте синхронизацией.
- Не меняйте блоки, сущности и игроков чужого мира из обработчика события другого мира. Отправьте действие в главный поток: `getServer().getScheduler().scheduleTask(this, () -> { ... })`.

Переход игрока или сущности в другой мир (`teleport` с другим миром) при параллельном тике ядро выполняет само в главном потоке после барьера, то есть с задержкой в один тик. Вернётся `true`, но новый мир у сущности станет только на следующем тике. Проверить, идёт ли сейчас параллельная фаза, можно через `getServer().isParallelLevelTickPhase()`.

## 8. Время мира (с версии 1.2.2)

Все методы в классе `Level`. Время мира это число от 0 до 23999 тиков (20 тиков = 1 секунда реального времени).

```java
import cn.nukkit.level.Level;
import cn.nukkit.level.TimeOfDay;

Level level = getServer().getDefaultLevel();

level.setTime(TimeOfDay.NOON);          // 6000, имена: DAY, NOON, SUNSET, NIGHT, MIDNIGHT, SUNRISE
level.addTime(5000);                    // сдвиг вперёд, с переходом через полночь (в том числе отрицательный)
level.freezeTime(13000);                // поставить время и остановить его
level.startTime();                      // снова пустить время
boolean stopped = level.isTimeStopped();
```

**Фазы дня.** `level.getDayPhase()` возвращает `DAY` (0 до 11999), `SUNSET` (12000 до 12999), `NIGHT` (13000 до 22999) или `SUNRISE` (23000 до 23999). Короткие проверки: `level.isDay()` и `level.isNight()`. Они считаются по часам мира, в отличие от старого `isDaytime()`, который смотрит на освещённость.

**Скорость времени.**
```java
level.setTimeSpeed(2.0);   // день идёт вдвое быстрее
level.setTimeSpeed(0.5);   // вдвое медленнее
level.setTimeSpeed(0);     // время не идёт
level.setTimeSpeed(1.0);   // нормально
```
Допустимые значения от 0 до 100, иначе будет `IllegalArgumentException`.

**Задачи по времени.** Выполняются каждый игровой день, когда время проходит нужную отметку:
```java
TimeTrigger t = level.onTime(TimeOfDay.SUNSET, () ->
        getServer().broadcastMessage("Скоро ночь, найдите укрытие!"));
// отменить: t.cancel();
```
Триггер срабатывает только при естественном ходе времени. Если время поставили вручную (`setTime`, `addTime`), триггеры не вызываются. Код триггера выполняется в потоке этого мира.

**События времени.**
```java
getServer().getEventBus().subscribe(new Listener() {
    @EventHandler
    public void onPhase(LevelDayPhaseChangeEvent e) {          // естественная смена фазы
        if (e.getTo() == TimeOfDay.Phase.NIGHT) { /* наступила ночь */ }
    }

    @EventHandler
    public void onTime(LevelTimeChangeEvent e) {                // любое явное изменение времени
        if (e.getNewTime() == 999) e.setCancelled();            // можно отменить
        e.setNewTime(...);                                      // или изменить новое значение
    }
});
```
`LevelTimeChangeEvent` вызывается при `setTime`, `addTime`, `freezeTime`, а также когда сервер пропускает ночь из-за сна. Если обработчик отменил событие, методы `setTime(TimeOfDay)`, `addTime` и `freezeTime` вернут `false`.

## 9. Эффекты (с версии 1.2.2)

Методы в классе `Entity` (работают для игроков и мобов).

```java
import cn.nukkit.entity.effect.Effect;
import cn.nukkit.entity.effect.EffectType;
import java.time.Duration;

entity.addEffect(EffectType.SPEED, 200, 1);                      // тики, усилитель (0 = уровень I)
entity.addEffect(EffectType.REGENERATION, Duration.ofSeconds(10), 0);

Effect e = Effect.builder(EffectType.STRENGTH)
        .seconds(30).level(2).hideParticles().build();           // level(2) = уровень II
entity.addEffect(e);
```

**Правила `addEffect`.** Более слабый или более короткий эффект того же типа игнорируется. Чтобы заменить эффект принудительно, используйте `setEffect(effect)`.

```java
entity.setEffect(weakerEffect);                       // всегда заменяет
int left = entity.getEffectRemainingTicks(EffectType.SPEED);   // 0, если эффекта нет
entity.extendEffect(EffectType.SPEED, 100);           // +5 секунд; отрицательное значение сокращает (минимум 1 тик)

entity.removeBadEffects();                            // вернёт, сколько убрано
entity.removeGoodEffects();
entity.removeEffects(eff -> eff.getAmplifier() > 2);  // по любому условию
boolean bad = entity.hasBadEffect();
entity.copyEffectsFrom(otherEntity);                  // скопировать все эффекты
```

**Пауза эффектов.** `entity.setEffectsPaused(true)` останавливает обратный отсчёт всех эффектов: они продолжают действовать, но оставшееся время не уменьшается. Клиент игрока по-прежнему рисует свой таймер, поэтому при `setEffectsPaused(false)` ядро заново отправляет клиенту оставшееся время.

**Наборы эффектов (пресеты).** Один раз регистрируете набор под именем и применяете к любому существу:
```java
EffectPresets.register("sprinter",
        Effect.builder(EffectType.SPEED).seconds(30).level(2).build(),
        Effect.builder(EffectType.JUMP_BOOST).seconds(30).build());

EffectPresets.apply(player, "sprinter");     // true, если набор есть; имена без учёта регистра
EffectPresets.remove(player, "sprinter");    // убрать эффекты набора
EffectPresets.names();                       // список имён
EffectPresets.unregister("sprinter");
```
Набор хранит копии эффектов: правка уже выданного эффекта набор не меняет. Класс потокобезопасен.

## 10. Планировщик с реальным временем (с версии 1.2.2)

```java
import java.time.Duration;

getServer().getScheduler().scheduleDelayedTask(this, () -> getLogger().info("Через секунду"),
        Duration.ofSeconds(1));
TaskHandler h = getServer().getScheduler().scheduleRepeatingTask(this, () -> { /* ... */ },
        Duration.ofMillis(500));          // каждые 10 тиков, минимум 1 тик
h.cancel();
```
Конвертеры: `Ticks.seconds(1.5)` даёт 30 тиков, `Ticks.minutes(1)` даёт 1200, `Ticks.of(Duration)` и `Ticks.toDuration(int)` переводят туда и обратно.

## 11. Перезарядки (с версии 1.2.2)

`Cooldowns<K>` хранит перезарядки по любому ключу (UUID игрока, имя, id способности). Время считается по реальным часам, лаги сервера не влияют. Потокобезопасно: из нескольких потоков перезарядку займёт ровно один.

```java
private final Cooldowns<UUID> dash = new Cooldowns<>();

if (dash.tryUse(player.getUniqueId(), Duration.ofSeconds(5))) {
    // способность сработала, перезарядка пошла
} else {
    long ms = dash.remainingMillis(player.getUniqueId());
    player.sendMessage("Подождите ещё " + (ms / 1000 + 1) + " с");
}
// dash.isReady(key), dash.reset(key), dash.clear(), dash.purgeExpired()
```

## Планируется

- Горячая перезагрузка отдельного плагина без рестарта сервера.
- Новый API событий на лямбдах без устаревших пометок.
- Аннотация, показывающая, в каком потоке работает обработчик.
