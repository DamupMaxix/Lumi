<h1 align="center">
    ✨ Lumi-MOT
</h1>
<p align="center">Форк Lumi: серверное ядро Minecraft Bedrock на Java с упором на производительность</p>

## О проекте
Lumi-MOT это форк [Lumi](https://github.com/KoshakMineDev/Lumi), который в свою очередь является жёстким форком [Nukkit-MOT](https://github.com/MemoriesOfTime/Nukkit-MOT/). Цель форка: ускорить ядро под нагрузкой и сделать его удобнее для авторов плагинов. Проект молодой, всё, что ещё не сделано, честно помечено ниже.

### Последние обновления
- **1.2.2**: новый API для плагинов: управление временем мира (скорость, фазы дня, задачи по времени), управление эффектами (пауза, продление, наборы), перезарядки, планировщик с `Duration`; всё покрыто тестами
- **1.2.1**: исправлена потеря сущностей при переходе между мирами в параллельном режиме; в релиз включена документация (`docs/`) и история обновлений
- **1.2.0**: нагрузочный замер и точный счётчик времени тика; параллельный тик миров ускорил тик примерно в 2.4 раза на тестовой нагрузке; документация в `docs/`
- **1.1.0**: первый релиз форка, параллельный тик миров, автоматические релизы

Полный список: [CHANGELOG.md](CHANGELOG.md)

### Чем мы отличаемся от Lumi
| Что | Статус |
|---|---|
| Параллельный тик миров: Overworld, Nether и End обрабатываются в отдельных потоках с барьером в конце тика. Включается в `settings.yml`: `performance.parallel-level-ticking: true` | Есть, экспериментально, выключено по умолчанию |
| Автоматические релизы: каждый пуш в `stable` собирает jar и публикует его в Releases | Есть |
| Документация и гайд по плагинам на русском | Есть |
| API плагинов: время мира, эффекты, пресеты эффектов, перезарядки, планировщик с `Duration` ([описание](docs/PLUGIN_GUIDE.md)) | Есть, проверено тестами |
| Асинхронные чанки: пул загрузки и генерации, приоритет по близости игроков | В плане |
| Новый API событий на лямбдах и горячая перезагрузка плагинов | В плане |
| Оптимизация сетевого стека | В плане |
| Ванильный AI мобов | В плане |
| Региональная многопоточность внутри одного мира | В плане, самый сложный этап |

Замер (4 ядра, 3 мира по 1500 зомби, без игроков): среднее время тика 7.16 мс при последовательной работе и 3.02 мс с параллельным тиком миров, то есть примерно в 2.4 раза быстрее. Это лучший случай с равной нагрузкой на все миры, на реальном сервере результат будет другим. Если почти все игроки в одном мире, выигрыш заметно меньше. Подробности и скрипт для повтора: [tools/bench](tools/bench/README.md).

### Что унаследовано от Lumi
1. Поддержка версий клиента 1.20.0 – 1.26.60 (минимальный протокол задаётся в конфиге)
2. Больше ванильных возможностей
3. Кастомные блоки
4. Кастомные зачарования
5. Улучшенная система AntiXray
6. Расширенный API (эффекты, еда, снаряды и т.д.)
7. Поддержка Mixin (изменение любого метода) через [Ignite](https://github.com/KoshakMineDEV/ignite-lumi)
8. Мобы через [MobPluginLumi](https://github.com/LuminiaDev/MobPluginLumi), встроенная поддержка в разработке

### Как установить
1. Установите Java 21 или новее (рекомендуется Azul Zulu 21)
2. Скачайте jar-файл из [Releases](https://github.com/DamupMaxix/Lumi/releases)
3. Запустите: `java -jar Lumi-MOT-1.2.2.jar`

Файл «Latest Build» в Releases это свежая сборка из ветки, а файл без `SNAPSHOT` в названии это стабильный релиз.

### Разработка плагинов
Для старта подойдёт [шаблон плагина](https://github.com/LuminiaDev/ExamplePlugin). Плагины, написанные под Lumi или Nukkit, должны загружаться без изменений. Если вы включаете параллельный тик миров, делайте общие данные плагина потокобезопасными.

### Документация
- [ТЗ и дорожная карта](docs/ROADMAP.md)
- [Гайд по написанию плагинов](docs/PLUGIN_GUIDE.md)
- [Нагрузочный замер](tools/bench/README.md)
- [Проверка API на живом сервере](tools/apitest/README.md)

### Нужна помощь?
Создайте обращение в [Issues](https://github.com/DamupMaxix/Lumi/issues) нашего репозитория.

## Maven
> Артефакты ниже публикует оригинальный проект Lumi. У Lumi-MOT пока нет собственного maven-репозитория, поэтому для разработки плагинов используется API Lumi 1.6.10 (он совместим).

Adding repo:
```xml
<repositories>
    <repository>
        <id>lumi-repository-snapshots</id>
        <url>https://repo.lumi.su/snapshots</url>
    </repository>
</repositories>
```

Adding dependency:
```xml
<dependency>
    <groupId>com.koshakmine</groupId>
    <artifactId>Lumi</artifactId>
    <version>1.6.10-SNAPSHOT</version>
</dependency>
```

## Gradle
Adding repo:
```kts
maven {
    name = "lumiRepositorySnapshots"
    url = uri("https://repo.lumi.su/snapshots")
}
```

Adding dependency:
```kts
compileOnly("com.koshakmine:Lumi:1.6.10-SNAPSHOT")
```

## Благодарности и основа проекта
[<img src="https://raw.githubusercontent.com/CloudburstMC/Nukkit/master/.github/images/logo.png" width="18"/>]() [Nukkit](https://github.com/CloudburstMC/Nukkit)  
[<img src="https://github.com/AllayMC/Allay/raw/master/docs/assets/logo/allay-chan-40x.png" width="18"/>]() [AllayMC](https://github.com/AllayMC/Allay)  
[<img src="https://avatars.githubusercontent.com/u/62042238?s=200&v=4" width="18"/>]() [Nukkit-MOT](https://github.com/MemoriesOfTime/Nukkit-MOT)  
[<img src="https://avatars.githubusercontent.com/u/99014792?s=200&v=4" width="18"/>]() [PowerNukkitX](https://github.com/PowerNukkitX/PowerNukkitX)  
[<img src="https://avatars.githubusercontent.com/u/20168691?s=200&v=4" width="18"/>]() [EaseCation Nukkit](https://github.com/EaseCation/Nukkit)  
[<img src="https://avatars.githubusercontent.com/u/26197131?v=4" width="18"/>]() [NukkitPetteriM1Edition](https://github.com/PetteriM1/NukkitPetteriM1Edition)
