[English](README.md) | **Русский**

### О проекте
**CatBot** — Telegram-бот на **Java 21** и **Spring Boot**, который переводит русский текст на фонетический «кошачий язык» и умеет расшифровывать кошачьи сообщения обратно на русский.

Проект спроектирован по принципам **KISS** и **SOLID** с упором на чистую слоистую архитектуру, версионирование схемы БД, контейнеризацию и полноценный мониторинг метрик в реальном времени.

### ✨ Основной функционал
* **Двусторонний переводчик:**
    * *Человеческий → Кошачий:* Кодирует русские буквы в комбинации кошачьих слогов (`Мяу`, `Мяф`, `Мяяу`, `Мя`) с разделителем `#`. На незнакомые символы, знаки препинания и латиницу кот шипит (`Шшш`).
    * *Кошачий → Человеческий:* Алгоритмический декодер на основе двух указателей (`CatTranslater`) разбирает входящие последовательности с `#` и восстанавливает исходный текст.
* **Регистрация и система отзывов:** Учёт пользователей в PostgreSQL и двухшаговый сценарий сбора отзывов через потокобезопасное состояние в памяти (`ConcurrentHashMap`) и двухрядную клавиатуру Telegram (`ReplyKeyboardMarkup`).
* **Мониторинг и наблюдаемость:** Кастомные бизнес-метрики (`catbot.registrations`, `catbot.translations` с разбивкой по направлению перевода, `catbot.hiss`) отдаются через **Spring Boot Actuator** и **Micrometer**, собираются **Prometheus** и отображаются на дашбордах **Grafana**.
* **Деплой одной командой:** Весь стек (бот, PostgreSQL, Prometheus и Grafana) упакован в **Docker Compose** с multi-stage сборкой образа.
* **Административная рассылка:** Команда sayToAll оповещения всех зарегистрированных пользователей (доступна только по `adminId`) с защитой от превышения лимитов Telegram API.

### 🛠 Стек технологий
* **Язык и фреймворк:** Java 21 (Pattern Matching `switch`), Spring Boot 3
* **Telegram API:** `telegrambots-springboot-longpolling-starter` (v7.x)
* **База данных:** PostgreSQL 16, Spring Data JPA (Hibernate), Flyway
* **Мониторинг:** Spring Boot Actuator, Micrometer, Prometheus, Grafana
* **Контейнеризация:** Multi-stage `Dockerfile` (Maven + Eclipse Temurin 21 Alpine JRE), Docker Compose

### 🚀 Быстрый запуск через Docker Compose

1. **Клонируйте репозиторий:**
   ```bash
   git clone https://github.com
   cd catbot-telegram
   ```

2. **Создайте файл `.env` в корне проекта (по образцу `.env.example`):**
   ```env
   BOT_TOKEN=ваш_токен_от_BotFather
   DB_URL=jdbc:postgresql://postgres:5432/catbot_db
   DB_USER=postgres
   DB_PASSWORD=ваш_пароль_от_бд
   ```

3. **Соберите и запустите все контейнеры:**
   ```bash
   docker compose up -d --build
   ```

4. **Откройте панели мониторинга:**
    * **Prometheus:** `http://localhost:9090/targets`
    * **Grafana:** `http://localhost:3000` (логин/пароль по умолчанию: `admin` / `admin`)