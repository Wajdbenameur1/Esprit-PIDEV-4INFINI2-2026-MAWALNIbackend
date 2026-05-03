# Mawalni — Backend API

## Overview

Mawalni is a Tunisian microfinance platform that provides accessible financial services including microloans, insurance, credit scoring, and partner commerce. This repository contains the **Spring Boot REST API** that powers the entire platform, serving four distinct user roles: Client, Admin, Expert, and Partner.

The backend exposes a comprehensive set of REST endpoints, a real-time WebSocket layer, and integrates three independent Python/FastAPI ML microservices for intelligent financial analysis.

---

## Features

### Core Financial Services
- **Microloan Management** — full lifecycle: request, approval, disbursement, repayment scheduling, penalty calculation
- **Insurance** — policy creation, pricing engine (ML-powered), renewal scheduler, cancellation workflow
- **Credit Scoring** — rule-based + ML hybrid scoring (BO3 XGBoost), credit pack management
- **Repayment Engine** — constant annuity, constant principal, deferred, in-fine, and early repayment plans
- **Blocked Accounts** — savings accounts with TMM-indexed interest rates (scraped from BCT)

### User & Identity
- JWT-based stateless authentication with role-based access control (RBAC)
- Google OAuth2 sign-in / sign-up
- Email verification, password reset, account activation
- KYC document upload (CIN front/back, payslip, bank document, signature)
- OCR-based document verification (Tesseract + AI vision model)
- Face ID photo capture at registration

### Partner & Commerce
- Partner enterprise management, service catalogue, stock management
- Customer order lifecycle (PENDING → CONFIRMED → PAID)
- Payment processing with 7% TVA, Paymee sandbox integration
- Partner commission tracking (2% Mawalni fee)
- Product offers, custom requests, line orders

### AI & ML Integration
- **BO1 / DSO1** (port 8001) — Project risk prediction using LDA + Logistic Regression hybrid model
- **BO2** (port 8002) — Collaborative filtering service recommendation engine
- **BO3/BO4/Credit** (port 8003) — Repayment plan recommendation (XGBoost), insurance pricing (Gradient Boosting), credit scoring, comment suggestion, fraud detection
- All ML services auto-launched at Spring Boot startup via dedicated `*ServiceLauncher` components

### Real-Time & Communication
- WebSocket / STOMP messaging for live chat (Client ↔ Expert)
- Real-time fraud alert broadcasting (`/topic/fraud-alerts`)
- Push notifications via WebSocket
- Email notifications (Gmail SMTP) for account events, repayment reminders, insurance renewals
- WhatsApp notifications via Twilio

### Admin & Monitoring
- Admin dashboard statistics (users, loans, insurance, projects, revenue, expenses, financial insights)
- Fraud detection dashboard with ML scoring
- System configuration (penalty rates, global settings)
- Blog & comment management with financial insight generation
- Partner commission reports with PDF export (iText7)

### Security & Infrastructure
- Spring Security with stateless JWT filter chain
- CORS configured for Angular frontend (localhost:4200)
- WebSocket JWT authentication interceptor
- Database migration via `@PostConstruct` DDL patches (no Flyway/Liquibase dependency)
- File uploads served as static resources (`/uploads/**`)
- Swagger/OpenAPI UI at `/swagger-ui.html`

---

## Tech Stack

### Backend
| Layer | Technology |
|---|---|
| Framework | Spring Boot 3.2.0 |
| Language | Java 17 |
| Build | Maven |
| Database | MySQL 8 |
| ORM | Spring Data JPA / Hibernate |
| Security | Spring Security + JWT (jjwt 0.12.6) |
| Real-time | Spring WebSocket / STOMP + SockJS |
| Reactive | Spring WebFlux (WebClient) |
| Email | Spring Mail (Gmail SMTP) |
| SMS/WhatsApp | Twilio |
| File Storage | Local filesystem + Cloudinary |
| PDF Generation | iText7 7.2.5 |
| OCR | Tesseract 4J 5.11.0 |
| API Docs | SpringDoc OpenAPI 2.5.0 |
| Utilities | Lombok, Gson, Jsoup, Apache HttpClient5 |

### ML Microservices (Python)
| Service | Port | Stack |
|---|---|---|
| DSO1 — Risk Prediction | 8001 | FastAPI, scikit-learn (LDA + Logistic Regression) |
| BO2 — Recommendations | 8002 | FastAPI, scikit-learn (K-Means, collaborative filtering) |
| BO3/BO4/Credit/Fraud | 8003 | FastAPI, XGBoost, Gradient Boosting, rule-based scoring |

### External Integrations
- **Google Identity Services** — OAuth2 token verification
- **Paymee** — Tunisian payment gateway (sandbox)
- **OpenRouter AI** — LLM for financial chatbot (Gemma 4 free tier)
- **BCT / OIF** — TMM rate scraping (Jsoup)
- **Cloudinary** — Image/file CDN

---

## Architecture

```
backend-mawalni/
├── src/main/java/tn/esprit/backendmawalni/
│   ├── BackendMawalniApplication.java      # Entry point
│   ├── config/                             # Security, WebSocket, CORS, DB migration
│   │   ├── SecurityConfig.java             # JWT filter chain, RBAC rules
│   │   ├── WebSocketConfig.java            # STOMP broker, 50MB message limit
│   │   ├── JwtAuthenticationFilter.java    # JWT validation per request
│   │   ├── WebSocketAuthInterceptor.java   # JWT auth for WebSocket handshake
│   │   └── DatabaseMigrationConfig.java    # @PostConstruct DDL patches
│   ├── controller/                         # REST controllers (40+)
│   ├── service/                            # Business logic layer
│   ├── repository/                         # Spring Data JPA repositories (39)
│   ├── entities/                           # JPA entities (38)
│   ├── dto/                                # Data Transfer Objects
│   ├── ml/                                 # ML service launchers
│   │   ├── MlServiceLauncher.java          # BO3/BO4 on port 8003
│   │   ├── Bo1ServiceLauncher.java         # DSO1 on port 8001
│   │   └── Bo2ServiceLauncher.java         # BO2 on port 8002
│   ├── client/                             # WebClient / RestTemplate clients
│   └── exceptions/                         # Custom exception handlers
├── ml-service/                             # Python FastAPI — BO3/BO4/Credit/Fraud
│   ├── main.py                             # /recommend-plan, /insurance-pricing,
│   │                                       # /credit-score, /predict (fraud),
│   │                                       # /api/comments/suggest
│   ├── bo2_main.py                         # BO2 recommendation endpoints
│   └── models/                             # Trained .joblib model files
├── mawalni_dso1_api/                       # Python FastAPI — DSO1 risk prediction
│   ├── main.py                             # /api/dso1/predict
│   ├── models/                             # Trained .pkl model files
│   └── train_and_save.py                   # Model training script
└── src/main/resources/
    ├── application.properties
    └── ml/                                 # BO3/BO4 model files (classpath)
```

### Key Design Decisions

- **ML Auto-Launch** — Each `*ServiceLauncher` copies model files to a temp directory and spawns a `uvicorn` subprocess at startup. Spring detects if the port is already in use and skips re-launch.
- **No Flyway/Liquibase** — Schema evolution is handled by `DatabaseMigrationConfig` using `JdbcTemplate.execute()` with `@PostConstruct`, keeping migrations simple and idempotent.
- **DTO Pattern** — All API responses use DTOs to prevent JPA circular serialization (e.g., `BlogDTO`, `CommentDTO`, `ChatMessageDTO`).
- **Stateless Sessions** — `SessionCreationPolicy.STATELESS` with JWT in `Authorization` header. WebSocket uses the same JWT passed in STOMP `CONNECT` headers.
- **Media in Chat** — Chat file attachments (images, audio, PDF) are stored in `uploads/chat/` and referenced by URL in the message content using the format `MEDIA:type|filename|url`.

---

## Contributors

| Name | Role | Module |
|---|---|---|
| Wajd Benameur | Full-Stack Lead | Auth, Chat, Blog, Expert Dashboard, ML Integration |
| Hend Ben Ameur | Backend Developer | Admin Dashboard, Statistics, Commissions |
| Ghalia | Backend Developer | Insurance, Cloudinary, KYC |
| Ameni Bouazzi | Backend Developer | Microloans, Repayments, Credit Scoring |
| Elbheyem | Backend Developer | Fraud Detection, Supplier Cards, Transactions |

---

## Academic Context

This project was developed as part of the **4th-year Software Engineering** curriculum at **ESPRIT — École Supérieure Privée d'Ingénierie et de Technologies**, Tunis, Tunisia.

- **Academic Year:** 2025–2026
- **Project Type:** End-of-year integration project (Projet de Fin d'Études — PFE)
- **Supervisor:** Sirine Naifar, Chahnez Sardouk, Aymen Slemi
- **Institution:** ESPRIT, Tunisia

---

## Getting Started

### Prerequisites

| Tool | Version |
|---|---|
| Java | 17+ |
| Maven | 3.8+ |
| MySQL | 8.0+ |
| Python | 3.10+ |
| Tesseract OCR | 4.x (Windows: `C:/Program Files/Tesseract-OCR`) |

### 1. Database Setup

```sql
CREATE DATABASE mawalni CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

The schema is auto-created by Hibernate (`ddl-auto=update`) on first run.

### 2. Configuration

Edit `src/main/resources/application.properties`:

```properties
# Database
spring.datasource.url=jdbc:mysql://localhost:3306/mawalni
spring.datasource.username=root
spring.datasource.password=your_password

# Email (Gmail App Password)
spring.mail.username=your_email@gmail.com
spring.mail.password=your_app_password

# Tesseract OCR path
ocr.tessdata.path=C:/Program Files/Tesseract-OCR/tessdata
```

### 3. Python Dependencies

```bash
cd ml-service
pip install fastapi uvicorn joblib scikit-learn xgboost numpy pydantic

cd ../mawalni_dso1_api
pip install fastapi uvicorn scikit-learn numpy pydantic
```

### 4. Run the Application

```bash
cd backend-mawalni
./mvnw spring-boot:run
```

The ML microservices start automatically. On first run:
- Spring Boot starts on **port 8082**
- DSO1 FastAPI starts on **port 8001**
- BO2 FastAPI starts on **port 8002**
- BO3/BO4/Credit FastAPI starts on **port 8003**

### 5. API Documentation

Once running, access the interactive Swagger UI:

```
http://localhost:8082/swagger-ui.html
```

---

## Acknowledgments

- **Spring Boot** team for the excellent framework and ecosystem
- **FastAPI** for the lightweight, high-performance Python API framework
- **scikit-learn** and **XGBoost** communities for the ML libraries
- **ESPRIT** faculty and supervisors for academic guidance
- **Paymee** for providing sandbox access to the Tunisian payment gateway
- **OpenRouter** for free-tier LLM access enabling the financial AI chatbot
