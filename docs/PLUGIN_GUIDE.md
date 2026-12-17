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

## Планируется

- Горячая перезагрузка отдельного плагина без рестарта сервера.
- Новый API событий на лямбдах без устаревших пометок.
- Аннотация, показывающая, в каком потоке работает обработчик.
