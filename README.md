# ML Experiment Tracker 🧪

A **production-quality Spring Boot backend** for registering, tracking, and auditing machine learning experiments.

Built as a learning reference project demonstrating:
- Layered architecture (Controller → Service → Repository)
- JPA/Hibernate with PostgreSQL
- Bean Validation + Global Exception Handling
- Audit logging with Spring AOP
- Flyway database migrations
- Comprehensive JUnit 5 + Mockito unit tests

---

## 📁 Project Structure

```
src/
├── main/java/com/mltracker/
│   ├── MlTrackerApplication.java      # Entry point
│   ├── controller/
│   │   └── ExperimentController.java  # REST endpoints
│   ├── service/
│   │   ├── ExperimentService.java     # Interface (contract)
│   │   └── ExperimentServiceImpl.java # Business logic
│   ├── repository/
│   │   ├── ExperimentRepository.java
│   │   └── AuditLogRepository.java
│   ├── entity/
│   │   ├── Experiment.java
│   │   ├── Hyperparameter.java
│   │   ├── EvaluationMetric.java
│   │   └── AuditLog.java
│   ├── dto/
│   │   ├── request/
│   │   │   ├── CreateExperimentRequest.java
│   │   │   └── UpdateExperimentRequest.java
│   │   └── response/
│   │       └── ExperimentResponse.java
│   ├── enums/
│   │   └── ExperimentStatus.java
│   ├── exception/
│   │   ├── ExperimentNotFoundException.java
│   │   ├── DuplicateExperimentException.java
│   │   └── GlobalExceptionHandler.java
│   ├── mapper/
│   │   └── ExperimentMapper.java
│   └── audit/
│       └── AuditAspect.java
└── main/resources/
    ├── application.yml
    └── db/migration/
        └── V1__init_schema.sql
```

---

## 🚀 Running Locally

### Option 1 — Docker Compose (Recommended)

```bash
# Start both PostgreSQL and the app
docker-compose up -d

# View logs
docker-compose logs -f app

# Stop everything
docker-compose down
```

### Option 2 — Run App Separately

**Step 1:** Start PostgreSQL

```bash
docker run --name ml-tracker-db \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -e POSTGRES_DB=ml_tracker \
  -p 5432:5432 \
  -d postgres:15
```

**Step 2:** Run the application

```bash
mvn spring-boot:run
```

Or with custom DB credentials:

```bash
DB_USERNAME=myuser DB_PASSWORD=mypass DB_NAME=mydb mvn spring-boot:run
```

**Step 3:** Verify it's running

```bash
curl http://localhost:8080/api/v1/experiments
# Returns: []
```

---

## 🧪 Running Tests

```bash
# Run all tests
mvn test

# Run only service tests
mvn test -Dtest=ExperimentServiceTest

# Run only controller tests
mvn test -Dtest=ExperimentControllerTest

# Run with coverage report
mvn test jacoco:report
```

---

## 📡 API Reference

Base URL: `http://localhost:8080/api/v1`

### Endpoints

| Method   | Endpoint                        | Description                         |
|----------|---------------------------------|-------------------------------------|
| `POST`   | `/experiments`                  | Register a new experiment            |
| `GET`    | `/experiments`                  | List all experiments (filter support)|
| `GET`    | `/experiments/{id}`             | Get experiment with full details     |
| `PUT`    | `/experiments/{id}`             | Update experiment                    |
| `DELETE` | `/experiments/{id}`             | Delete experiment                    |
| `GET`    | `/experiments/{id}/audit`       | Get audit history                    |

### Query Parameters (GET /experiments)

| Parameter   | Type   | Example        | Description               |
|-------------|--------|----------------|---------------------------|
| `modelName` | String | `BERT`         | Filter by model name       |
| `status`    | Enum   | `COMPLETED`    | Filter by status           |

---

### Create Experiment

**POST** `/api/v1/experiments`

```json
{
  "name": "bert-sentiment-v1",
  "description": "Fine-tuned BERT for binary sentiment classification",
  "modelName": "BERT",
  "modelVersion": "1.0.0",
  "datasetName": "IMDB Reviews",
  "datasetVersion": "v1.2",
  "createdBy": "researcher@lab.com",
  "hyperparameters": {
    "learning_rate": "0.00002",
    "batch_size": "32",
    "epochs": "5",
    "dropout": "0.3",
    "optimizer": "adam"
  },
  "evaluationMetrics": {
    "accuracy": 0.9342,
    "precision": 0.9289,
    "recall": 0.9401,
    "f1_score": 0.9344,
    "loss": 0.1823
  }
}
```

**Response 201 Created:**
```json
{
  "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "name": "bert-sentiment-v1",
  "description": "Fine-tuned BERT for binary sentiment classification",
  "modelName": "BERT",
  "modelVersion": "1.0.0",
  "datasetName": "IMDB Reviews",
  "datasetVersion": "v1.2",
  "status": "CREATED",
  "hyperparameters": {
    "learning_rate": "0.00002",
    "batch_size": "32",
    "epochs": "5",
    "dropout": "0.3",
    "optimizer": "adam"
  },
  "evaluationMetrics": {
    "accuracy": 0.9342,
    "precision": 0.9289,
    "recall": 0.9401,
    "f1_score": 0.9344,
    "loss": 0.1823
  },
  "createdAt": "2025-01-15T10:30:00",
  "updatedAt": "2025-01-15T10:30:00",
  "createdBy": "researcher@lab.com",
  "updatedBy": null
}
```

---

### Update Experiment

**PUT** `/api/v1/experiments/{id}`

```json
{
  "status": "RUNNING",
  "description": "Updated description after re-run",
  "updatedBy": "researcher@lab.com",
  "evaluationMetrics": {
    "accuracy": 0.9512,
    "loss": 0.1102
  }
}
```

---

### Validation Error Response (400)

```json
{
  "status": 400,
  "error": "Validation Failed",
  "message": "One or more fields failed validation. See fieldErrors for details.",
  "timestamp": "2025-01-15T10:30:00",
  "fieldErrors": {
    "name": "Name must be between 3 and 255 characters",
    "modelVersion": "Version must follow semantic versioning format (e.g., 1.0 or 1.0.0)"
  }
}
```

---

### Audit History Response

**GET** `/api/v1/experiments/{id}/audit`

```json
[
  {
    "id": "7ab12c34-...",
    "experimentId": "3fa85f64-...",
    "action": "UPDATED",
    "changedBy": "researcher@lab.com",
    "changeSummary": "Status: CREATED → RUNNING. Evaluation metrics replaced.",
    "createdAt": "2025-01-15T11:45:00"
  },
  {
    "id": "1bc23d45-...",
    "experimentId": "3fa85f64-...",
    "action": "CREATED",
    "changedBy": "system",
    "changeSummary": "Experiment 'bert-sentiment-v1' created with model BERT v1.0.0",
    "createdAt": "2025-01-15T10:30:00"
  }
]
```

---

## 🔄 Experiment Status State Machine

```
CREATED ──────► RUNNING ──────► COMPLETED
   │               │                │
   └──► ARCHIVED ◄─┴────► FAILED    │
                              │      │
                              └──────► ARCHIVED
```

Only valid transitions are allowed. Invalid transitions return `400 Bad Request`.

---

## 🗄️ Database Schema

```
experiments
├── id              UUID (PK)
├── name            VARCHAR(255) UNIQUE NOT NULL
├── description     TEXT
├── model_name      VARCHAR(255) NOT NULL
├── model_version   VARCHAR(50) NOT NULL
├── dataset_name    VARCHAR(255) NOT NULL
├── dataset_version VARCHAR(50)
├── status          VARCHAR(50) NOT NULL
├── created_at      TIMESTAMP
├── updated_at      TIMESTAMP
├── created_by      VARCHAR(100)
└── updated_by      VARCHAR(100)

hyperparameters
├── id              UUID (PK)
├── experiment_id   UUID (FK → experiments.id CASCADE)
├── param_key       VARCHAR(255) NOT NULL
└── param_value     VARCHAR(255) NOT NULL
[UNIQUE: experiment_id + param_key]

evaluation_metrics
├── id              UUID (PK)
├── experiment_id   UUID (FK → experiments.id CASCADE)
├── metric_name     VARCHAR(255) NOT NULL
└── metric_value    DOUBLE PRECISION NOT NULL
[UNIQUE: experiment_id + metric_name]

audit_logs
├── id              UUID (PK)
├── experiment_id   UUID (plain column, no FK — survives deletion)
├── action          VARCHAR(100) NOT NULL
├── changed_by      VARCHAR(100)
├── change_summary  TEXT
└── created_at      TIMESTAMP
```

---

## 🛠️ Tech Stack

| Technology         | Version | Purpose                                  |
|--------------------|---------|------------------------------------------|
| Java               | 17      | Core language (LTS)                      |
| Spring Boot        | 3.2.0   | Application framework                    |
| Spring Data JPA    | 3.2.0   | ORM / data access                        |
| Hibernate          | 6.4.x   | JPA implementation                       |
| PostgreSQL         | 15      | Relational database                      |
| Flyway             | 9.x     | Database migration management            |
| Lombok             | 1.18.x  | Boilerplate reduction                    |
| Spring AOP         | 6.1.x   | Cross-cutting concerns (audit logging)   |
| JUnit 5            | 5.10.x  | Unit testing framework                   |
| Mockito            | 5.x     | Mocking in unit tests                    |
| AssertJ            | 3.x     | Fluent assertion library                 |
| Maven              | 3.9.x   | Build tool                               |
| Docker             | -       | Containerization                         |

---

## 💡 Key Design Decisions

| Decision | Reasoning |
|---|---|
| UUID primary keys | Safe for distributed systems; no sequential ID leaking |
| EnumType.STRING | Immune to enum reordering; self-documenting in DB |
| FetchType.LAZY | Avoids loading children on every query (performance) |
| Flyway migrations | Version-controlled schema changes; never use ddl-auto in production |
| DTOs separate from entities | Decouples API contract from DB schema; controls what's exposed |
| Service interface | Enables easy mocking; follows Dependency Inversion Principle |
| AuditLog without FK | Audit records survive experiment deletion (compliance) |
| AOP audit logging | Cross-cutting concern stays out of business logic |
| @Transactional | Atomicity: audit log + main change succeed or fail together |

---

## 🚧 Production Improvements

- **Authentication**: Add Spring Security + JWT so `createdBy`/`updatedBy` is populated from token claims
- **Pagination**: Switch `findAll()` to `findAll(Pageable)` to avoid loading entire table
- **Caching**: Add Redis via `@Cacheable` on frequently read experiments
- **Event-driven audit logs**: Publish to Kafka; separate audit consumer makes writes non-blocking
- **Soft deletes**: Add `deleted_at` column instead of hard deletes for data recoverability
- **API Documentation**: Add SpringDoc OpenAPI for auto-generated Swagger UI
- **Testcontainers**: Replace H2 with real PostgreSQL container for integration tests
- **Rate limiting**: Add Bucket4j or Spring Cloud Gateway for API protection
- **Observability**: Integrate Micrometer → Prometheus → Grafana for metrics dashboards

---

## 📄 License

MIT License — free to use as a learning reference or project base.
