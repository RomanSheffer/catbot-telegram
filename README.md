# 🐾 CatBot — Bidirectional Russian-to-Cat Telegram Translator

---


**English** | [Русский](README.ru.md)

### Overview
**CatBot** is a Telegram bot built with **Java 21** and **Spring Boot** that translates Russian text into a custom phonetic "cat language" and decodes cat messages back into Russian.

The project was designed following **KISS** and **SOLID** principles with a focus on clean architecture, database schema versioning, containerization, and real-time observability.

### ✨ Key Features
* **Bidirectional Translation:**
    * *Human → Cat:* Converts Russian text into cat syllables (`Мяу`, `Мяф`, `Мяяу`, `Мя`) separated by `#`. Unknown characters, punctuation, or Latin symbols trigger a cat hiss (`Шшш`).
    * *Cat → Human:* Parses incoming `#`-delimited cat sequences using a custom two-pointer decoder (`CatTranslater`) and restores the original Russian text.
* **User Registration & Feedback:** Persistent user tracking in PostgreSQL and stateful two-step review collection (`ConcurrentHashMap` session state) via a custom two-row Telegram `ReplyKeyboardMarkup`.
* **Production Observability:** Custom business metrics (`catbot.registrations`, `catbot.translations` tagged by direction, `catbot.hiss`) exposed via **Spring Boot Actuator** and **Micrometer**, scraped by **Prometheus**, and visualized in **Grafana**.
* **One-Command Deployment:** Fully containerized stack (Application + PostgreSQL + Prometheus + Grafana) orchestrated with **Docker Compose**.
* **Admin Broadcast:** A mass-messaging command "sayToAll" to notify all registered users (restricted to `adminId`) with built-in rate-limit throttling for the Telegram API.

### 🛠 Tech Stack
* **Language & Core:** Java 21 (Pattern Matching `switch`, Records/Streams), Spring Boot 3
* **Telegram API:** `telegrambots-springboot-longpolling-starter` (v7.x)
* **Database & Migrations:** PostgreSQL 16, Spring Data JPA (Hibernate), Flyway
* **Monitoring:** Spring Boot Actuator, Micrometer, Prometheus, Grafana
* **DevOps:** Multi-stage `Dockerfile` (Maven + Eclipse Temurin 21 Alpine JRE), Docker Compose

### 🏗 Architecture
```text
┌──────────────┐      Long Polling      ┌──────────────────────┐
│ Telegram API │ ◄────────────────────► │   CatBot (Spring)    │
└──────────────┘                        └──────────┬───────────┘
                                                   │
                         ┌─────────────────────────┼─────────────────────────┐
                         ▼                         ▼                         ▼
              ┌────────────────────┐    ┌────────────────────┐    ┌────────────────────┐
              │   PostgreSQL 16    │    │    Actuator /      │    │   CatTranslater    │
              │  (Flyway + JPA)    │    │    Micrometer      │    │ (Cipher & Decoder) │
              └──────────┬─────────┘    └──────────┬─────────┘    └────────────────────┘
                         │                         │
                         │        ┌────────────────┘
                         ▼        ▼
                   ┌────────────────────┐
                   │     Prometheus     │
                   └──────────┬─────────┘
                              ▼
                   ┌────────────────────┐
                   │      Grafana       │
                   └────────────────────┘
```

### 🚀 Quick Start (Docker Compose)

1. **Clone the repository:**
   ```bash
   git clone https://github.com
   cd catbot-telegram
   ```

2. **Configure environment variables:**
   Create a `.env` file in the root directory based on `.env.example`:
   ```env
   BOT_TOKEN=your_telegram_bot_token
   DB_URL=jdbc:postgresql://postgres:5432/catbot_db
   DB_USER=postgres
   DB_PASSWORD=your_secure_password
   ```

3. **Build and run the stack:**
   ```bash
   docker compose up -d --build
   ```

4. **Access monitoring interfaces:**
    * **Prometheus Targets:** `http://localhost:9090/targets`
    * **Grafana Dashboard:** `http://localhost:3000` (default credentials: `admin` / `admin`)

---

