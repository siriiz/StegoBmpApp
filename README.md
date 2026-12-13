## Стеганография LSB в BMP-изображениях (`StegoBmpApp`)

Приложение на Java 17 и JavaFX 17.0.2 для скрытия и извлечения текстовых сообщений в изображениях формата BMP методом наименьшего значащего бита (LSB) с логированием через Log4j 2 и модульными тестами на JUnit 5.

## Запуск

На Windows запустите `run.bat` (переключает консоль на UTF-8 и запускает приложение). Готовый JAR также можно запустить командой:
`java -Dfile.encoding=UTF-8 -jar .\build\app\StegoBmpApp-1.0-all.jar`. В IntelliJ IDEA выберите JDK 17 для проекта и Gradle, затем запустите задачу `runFatJar` (точка входа — `ru.sut.stego.Launcher`, главное окно — `ru.sut.stego.MainApp` и `ru.sut.stego.ui.MainController`).

## Сборка

Для сборки в терминале установите `JAVA_HOME` на каталог JDK 17 и выполните `.\gradlew.bat fatJar`. JAR находится в `build/app/` (`StegoBmpApp-1.0-all.jar`).

## Основные модули и тесты

* `ru.sut.stego.BmpCodec` и `ru.sut.stego.LsbSteganography` — чтение/запись BMP и внедрение/извлечение данных методом LSB.
* `src/main/resources/log4j2.xml` — конфигурация логирования в кодировке UTF-8.
* `src/test/java/ru/sut/stego/LsbSteganographyTest` — модульные тесты (`.\gradlew.bat test`).
