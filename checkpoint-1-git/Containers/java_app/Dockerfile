# Java-приложение: компилируем App.java и запускаем с JDBC-драйвером PostgreSQL.
# Сборка вынесена в отдельный stage, чтобы в итоговый образ не попал JDK.
FROM eclipse-temurin:17-jdk AS build

WORKDIR /build

# Исходник приложения
COPY App.java .

# JDBC-драйвер PostgreSQL (единственная внешняя зависимость приложения)
ADD https://repo1.maven.org/maven2/org/postgresql/postgresql/42.7.2/postgresql-42.7.2.jar ./postgresql.jar

# Компиляция
RUN javac -encoding UTF-8 App.java

# --- runtime ---
FROM eclipse-temurin:17-jre

WORKDIR /app

# Запускаем приложение не от root
RUN groupadd --system app && useradd --system --gid app app

COPY --from=build /build/App.class /build/postgresql.jar ./

USER app

# Приложение ходит в PostgreSQL по адресу db:5432 (имя сервиса в docker-compose)
CMD ["java", "-cp", ".:postgresql.jar", "App"]
