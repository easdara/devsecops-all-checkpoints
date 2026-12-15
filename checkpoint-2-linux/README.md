# Контрольная точка 2 — Linux / CI

**Задание (LXP):** разработать простое приложение на Java. В GitLab CI или GitHub Actions
сделать пайплайн, который тестирует приложение и собирает исполняемый файл в артефакты.

**Дедлайн в LXP:** 29.11.2026 (срок пропущен, загрузка ответа закрыта — просить преподавателя открыть сдачу).

## Что внутри

```
checkpoint-2-linux/
├── pom.xml
├── src/main/java/ru/ithb/linux/App.java       # приложение
├── src/test/java/ru/ithb/linux/AppTest.java   # JUnit 5 тесты
└── .github/workflows/ci.yml                   # пайплайн GitHub Actions
```

Что делает пайплайн:

1. разворачивает JDK 17 (Temurin) с кэшем Maven;
2. запускает `mvn clean verify` — компиляция + тесты;
3. делает smoke-run собранного JAR;
4. загружает `target/checkpoint-2-linux.jar` в артефакты workflow;
5. сохраняет отчёты surefire.

## Локальный запуск

```bash
mvn clean verify
java -jar target/checkpoint-2-linux.jar "DevSecOps"
```

Ожидаемый вывод:

```
Hello, DevSecOps!
2 + 3 = 5
```

## Что приложить к ответу

1. Ссылку на репозиторий GitHub с этим проектом.
2. Скриншот успешного запуска workflow (зелёная галочка) и блока **Artifacts**
   с файлом `checkpoint-2-linux-jar`.
3. Скриншот локального `mvn clean verify` / запуска JAR.

## GitLab CI (если сдаёте через локальный GitLab)

Если преподаватель требует именно GitLab, замените workflow на `.gitlab-ci.yml`:

```yaml
stages: [test, package]

test:
  stage: test
  image: maven:3.9-eclipse-temurin-17
  script:
    - mvn -B clean test
  artifacts:
    when: always
    reports:
      junit: target/surefire-reports/TEST-*.xml

package:
  stage: package
  image: maven:3.9-eclipse-temurin-17
  script:
    - mvn -B -DskipTests package
  artifacts:
    paths:
      - target/checkpoint-2-linux.jar
    expire_in: 1 week
```

## Публикация (когда будет команда)

```bash
cd checkpoint-2-linux
git init
git add .
git commit -m "feat: java app with GitHub Actions CI and jar artifact"
git branch -M main
git remote add origin https://github.com/easdara/devsecops-checkpoint-2-linux.git
git push -u origin main
```

## Репозиторий

<https://github.com/easdara/devsecops-checkpoint-2-linux>
