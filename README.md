## STIWK3014 REAL-TIME PROGRAMMING _ GROUP PROJECT

### Group Info: 
**Group 6**
| No. | Name  | Matric Number |
| --- | --- | --- |
| 1 |  Lee Zi Ling | 303885 | 
| 2 |  Tan Su Chin | 304250 | 
| 3 |  Ng Ji Nee | 304458 | 
| 4 |  Yap Jun Hang | 305763| 
| 5 |  Liu Pei Yun | 305887 | 

# EV Charging Station Management System
**Live Demo:** [https://tansuchin.github.io/RTP-Project-Group_6/](https://tansuchin.github.io/RTP-Project-Group_6/)

A Java-based real-time EV charging station management system with a live web dashboard. The application accepts charging requests, assigns compatible charging ports, places vehicles in a waiting queue when no suitable port is available, processes charging tasks concurrently, and records station activity in PostgreSQL.

> **Project:** STIWK3014 Real-Time Programming — Group Project  
> **Implementation:** Java 17, Maven, PostgreSQL, HTML, CSS and JavaScript

## Contents

- [Project overview](#project-overview)
- [Main features](#main-features)
- [Technology stack](#technology-stack)
- [Architecture and request flow](#architecture-and-request-flow)
- [Project structure](#project-structure)
- [Requirements](#requirements)
- [Run the project locally](#run-the-project-locally)
- [Run the concurrency demonstrations](#run-the-concurrency-demonstrations)
- [API endpoints](#api-endpoints)
- [Database configuration](#database-configuration)
- [Deployment notes](#deployment-notes)
- [Assignment requirement mapping](#assignment-requirement-mapping)
- [Important implementation notes](#important-implementation-notes)

## Project overview

The system models an EV charging station with charging ports of different charging types (`Standard` and `Fast`). An administrator uses the browser dashboard to submit a vehicle ID and preferred charging type. The Java backend checks whether the vehicle already has an active request, finds a compatible available port, or adds the vehicle to the waiting queue.

Charging work is executed by a fixed-size Java thread pool. Progress is periodically written to PostgreSQL and retrieved by the dashboard. When a vehicle completes charging, the backend attempts to promote a compatible waiting vehicle to the released port.

The web interface is a static frontend. It communicates with the Java backend through HTTP JSON endpoints; the frontend itself does not connect directly to PostgreSQL.

## Main features

- **Live station dashboard:** displays vehicle totals, available ports, active charging sessions and waiting vehicles.
- **Charging port status:** shows port availability, charging type, current vehicle and charging progress.
- **New charging request:** accepts a vehicle ID and `Standard` or `Fast` charging preference.
- **Automatic port assignment:** selects an available port matching the requested charging type.
- **Waiting queue:** stores requests when no compatible port is available.
- **Concurrent charging tasks:** runs charging work using a fixed thread pool of five workers.
- **Progress persistence:** updates charging progress in PostgreSQL and retries failed progress updates up to five times.
- **Queue promotion:** after a charging session completes, attempts to assign the next compatible queued vehicle.
- **Activity history:** records events such as charging started, queue joined and charging completed.
- **Session recovery:** on backend startup, reloads sessions still marked as `Charging` and submits them using their saved progress.
- **Concurrency learning examples:** separate Java programs demonstrate thread creation, priorities/yield/interruption, joining, deadlock, synchronization, `ReentrantLock` and parallel streams.

## Technology stack

| Area | Technology |
|---|---|
| Backend | Java 17 |
| Build | Apache Maven |
| HTTP API | JDK `com.sun.net.httpserver.HttpServer` |
| JSON | Jackson Databind |
| Database | PostgreSQL (JDBC driver) |
| Frontend | HTML5, CSS3, vanilla JavaScript |
| Icons | Lucide browser library |
| Static hosting workflow | GitHub Actions / GitHub Pages |
| Container configuration | Dockerfile using Eclipse Temurin 17 |

## Architecture and request flow

```text
Browser
  |
  | HTML / CSS / JavaScript
  | GET /api/dashboard
  | POST /api/requests
  v
Java DashboardServer (HTTP API)
  |
  +---- DatabaseConnection ---- PostgreSQL
  |
  +---- ExecutorService (5 charging workers)
              |
              v
         ChargingTask
              |
              +---- update charging progress in PostgreSQL
              |
              +---- QueueManager.completeAndPromote(...)
                              |
                              +---- mark old session completed
                              +---- select compatible waiting vehicle
                              +---- create next session / release port
```

### Typical charging-request flow

1. The user enters a vehicle ID and chooses `Standard` or `Fast` in the dashboard.
2. `frontend/script.js` sends a JSON `POST` request to `/api/requests`.
3. `DashboardServer.handleChargingRequest()` validates the values and checks for a duplicate active or queued request.
4. The backend starts a database transaction and looks for a compatible available port using PostgreSQL row locking (`FOR UPDATE SKIP LOCKED`).
5. If a port is available, the backend creates a charging session, marks the port as charging, records an activity and submits a `ChargingTask` to the charging executor.
6. If no compatible port is available, the backend inserts the vehicle into `waiting_queue` and records the queue event.
7. `ChargingTask` updates progress in the database at 20% increments, sleeping for 60 seconds between increments.
8. At 100%, the task calls `QueueManager.completeAndPromote()` to complete the session and attempt to start the next compatible waiting vehicle.
9. The frontend polls `/api/dashboard` every three seconds and redraws the dashboard with the latest data.

## Project structure

```text
RTP-Project-Group_6-main/
├── .github/
│   └── workflows/
│       └── static.yml              # Publishes the frontend folder to GitHub Pages
├── frontend/
│   ├── index.html                  # Dashboard page structure
│   ├── script.js                   # API calls, rendering, forms, polling and UI events
│   └── style.css                   # Dashboard styling and responsive layout
├── src/main/java/
│   ├── Main.java                   # Standalone basic charging-thread demonstration
│   ├── concurrencydemo/
│   │   ├── LivenessProblemDemo.java
│   │   ├── LockDemo.java
│   │   ├── ParallelStreamProcessor.java
│   │   ├── SynchronizationDemo.java
│   │   ├── TestConcurrentProgram.java
│   │   ├── ThreadCreationDemo.java
│   │   └── ThreadJoinDemo.java
│   ├── databasetesting/
│   │   ├── ChargingPortTest.java
│   │   ├── ChargingSessionTest.java
│   │   ├── DatabaseTest.java
│   │   └── WaitingQueueTest.java
│   └── realsystem/
│       ├── ChargingPoint.java
│       ├── ChargingTask.java
│       ├── DashboardServer.java
│       ├── DatabaseConnection.java
│       ├── QueueManager.java
│       ├── StationActivity.java
│       └── Vehicle.java
├── docs/
│   └── CODE_NAVIGATION_GUIDE.md    # Recommended file-by-file learning path
├── Dockerfile
├── pom.xml
└── README.md
```

## Requirements

Install the following before running locally:

- Java Development Kit (JDK) 17 or later (the Maven project targets Java 17).
- Apache Maven 3.9+.
- Python 3 (only needed for the simple local frontend web server), or another static-file server.
- Access to a PostgreSQL database containing the tables and columns used by this project.

Check installations:

```bash
java -version
mvn -version
python --version
```

## Run the project locally

The project has two separately started parts: the Java backend and the static frontend. Start the backend first.

### 1. Configure the database environment variables

The backend reads its database settings from environment variables. It does not contain a checked-in database configuration file.

**PowerShell (Windows):**

```powershell
$env:DB_URL = "jdbc:postgresql://YOUR_HOST:5432/YOUR_DATABASE?sslmode=require"
$env:DB_USER = "YOUR_DATABASE_USER"
$env:DB_PASSWORD = "YOUR_DATABASE_PASSWORD"
$env:PORT = "8080"
```

Replace the placeholders with the JDBC connection details for your PostgreSQL database. Keep credentials private; do not commit them to Git.

### 2. Build the Java backend

Run these commands from the repository root (the directory containing `pom.xml`):

```bash
mvn clean package dependency:copy-dependencies -DskipTests
```

This compiles the Java source and copies runtime dependencies into `target/dependency`.

### 3. Start the Java API server

**PowerShell (Windows):**

```powershell
java -cp "target/classes;target/dependency/*" realsystem.DashboardServer
```

**macOS / Linux:**

```bash
java -cp "target/classes:target/dependency/*" realsystem.DashboardServer
```

The backend uses port `8080` by default. It can be changed with the `PORT` environment variable.

When startup succeeds, the console reports the API URLs. The server performs charging-session recovery and checks for waiting vehicles that can use currently available ports before it begins serving requests.

### 4. Point the frontend at your local backend

Open `frontend/script.js`. At the top, the repository currently selects the deployed backend:

```javascript
const API_BASE_URL = "https://rtp-project-group-6.onrender.com";
//const API_BASE_URL = "http://localhost:8080";
```

For local backend development, comment out the deployed URL and enable the localhost URL:

```javascript
//const API_BASE_URL = "https://rtp-project-group-6.onrender.com";
const API_BASE_URL = "http://localhost:8080";
```

Save the file. This is necessary because the frontend otherwise sends API requests to the hosted backend rather than your local Java process.

### 5. Start the frontend

Open a **second terminal** and run:

```bash
cd frontend
python -m http.server 5500
```

Then open:

```text
http://localhost:5500
```

The dashboard should load its data from `http://localhost:8080/api/dashboard`. Keep both terminal windows running.

### 6. Try a charging request

1. Open the dashboard.
2. Enter a vehicle ID (for example, `EV-TEST-01`).
3. Select `Standard` or `Fast`.
4. Submit the request.
5. Observe whether the vehicle is assigned to a compatible available port or added to the waiting queue.
6. Watch the port progress and activity log refresh.

**Note:** the charging task sleeps for 60 seconds between progress updates. The first visible progress update is written when the task begins; subsequent progress changes are deliberately slow. Do not expect a full charging cycle to finish immediately.

## Run the concurrency demonstrations

These classes are independent command-line demonstrations; they are not launched by opening the dashboard.

Run from the repository root after building the project. Example for PowerShell:

```powershell
java -cp "target/classes;target/dependency/*" concurrencydemo.TestConcurrentProgram
```

Other demonstrations:

```powershell
java -cp "target/classes;target/dependency/*" concurrencydemo.ThreadCreationDemo
java -cp "target/classes;target/dependency/*" concurrencydemo.ThreadJoinDemo
java -cp "target/classes;target/dependency/*" concurrencydemo.LivenessProblemDemo
java -cp "target/classes;target/dependency/*" concurrencydemo.SynchronizationDemo
java -cp "target/classes;target/dependency/*" concurrencydemo.LockDemo
java -cp "target/classes;target/dependency/*" concurrencydemo.ParallelStreamProcessor
```

Basic charging-thread example:

```powershell
java -cp "target/classes;target/dependency/*" Main
```

`TestConcurrentProgram` runs the combined demonstrations in sequence: thread creation, thread influencing, joining, deadlock detection, synchronization, Lock usage and parallel-stream processing.

## API endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/dashboard` | Returns dashboard statistics, port data, queue data, port histories and activity records. |
| `POST` | `/api/requests` | Accepts a JSON charging request and assigns a port or adds the vehicle to the waiting queue. |

Example request body:

```json
{
  "vehicleId": "EV-TEST-01",
  "chargingType": "Standard"
}
```

The accepted charging types are exactly `Standard` and `Fast`. The backend can respond with `201` when the request is accepted, `400` for invalid input, `409` when the vehicle already has an active/queued request, `405` for an unsupported HTTP method, or `500` for an internal processing error.

## Database configuration

The Java code expects a PostgreSQL database with these tables:

- `vehicles`
- `charging_ports`
- `charging_sessions`
- `waiting_queue`
- `station_activities`

The SQL statements in `DashboardServer`, `ChargingTask`, `QueueManager`, `StationActivity` and the database test classes show the required column names and relationships. Examples include `vehicle_id`, `vehicle_type`, `port_id`, `port_status`, `charging_type`, `charging_progress`, `session_status`, `start_time`, `end_time`, `queue_position`, `preferred_charging_type`, `activity_type`, `description` and `created_at`.

**Important:** this repository does not include a SQL schema or database migration script. A compatible database and its initial charging-port records must already exist. If you are setting up a new database, obtain the group's actual schema/seed SQL rather than guessing column types, constraints or initial port data.

## Deployment notes

- `.github/workflows/static.yml` deploys only the `frontend/` directory to GitHub Pages when changes are pushed to `main` (or when manually triggered).
- `frontend/script.js` currently points to the hosted Render backend URL. A locally run frontend must be switched to `http://localhost:8080` as described above.
- `Dockerfile` builds and runs the Java API server on port `8080`. It does **not** copy or serve the frontend files; the frontend is deployed separately as static content.
- The Docker container also needs `DB_URL`, `DB_USER` and `DB_PASSWORD` supplied through the deployment environment. The Dockerfile does not embed database credentials.
- The backend uses the `PORT` environment variable when provided and defaults to `8080`.

## Assignment requirement mapping

The assignment specification asks for Java thread creation/Runnable objects, thread influencing, joining, liveness problems, synchronization of critical sections, the `Lock` interface, parallel streams and concurrent-program testing.

| Assignment requirement | Where to study it |
|---|---|
| Create threads and Runnable objects | `concurrencydemo/ThreadCreationDemo.java`; also `Main.java` and `realsystem/ChargingTask.java` |
| Thread influencing | `concurrencydemo/TestConcurrentProgram.java` — `testThreadInfluencing()`; `ThreadCreationDemo.java` uses priority, `yield()` and interruption |
| Joining threads | `concurrencydemo/ThreadJoinDemo.java`; `TestConcurrentProgram.testThreadJoining()` |
| Liveness problem / deadlock | `concurrencydemo/LivenessProblemDemo.java`; `TestConcurrentProgram.testDeadlock()` |
| Synchronize critical sections | `concurrencydemo/SynchronizationDemo.java`; `TestConcurrentProgram.testSynchronization()` |
| `Lock` interface and implementation | `concurrencydemo/LockDemo.java`; `TestConcurrentProgram.testLockInterface()` |
| Parallel streams, pipelines, reduction and performance | `concurrencydemo/ParallelStreamProcessor.java`; `TestConcurrentProgram.testParallelStreams()` |
| Test concurrent programs | `concurrencydemo/TestConcurrentProgram.java` |

The real application also uses `ExecutorService` in `DashboardServer`, database transactions and PostgreSQL row locks in `DashboardServer`/`QueueManager`, and concurrent charging tasks in `ChargingTask`.

## Important implementation notes

1. **The browser is not the backend.** `index.html`, `style.css` and `script.js` create the user interface; Java handles API requests, concurrency and database operations.
2. **The main server entry point is `realsystem.DashboardServer`, not `Main`.** `Main.java` is a standalone thread demonstration.
3. **A database is required.** The project cannot provide a functioning live dashboard without valid PostgreSQL environment variables, the expected schema and suitable seed data.
4. **No database schema file is included.** The SQL table/column requirements above are inferred from the queries in the source.
5. **Concurrency examples are separate demos.** They help demonstrate the course topics, while the actual system's production flow primarily uses an executor service and database transactions/row locking.
6. **Thread priority and `yield()` are scheduling hints.** They do not guarantee that a higher-priority thread runs first or that another thread will run immediately.
7. **The deadlock demonstrations intentionally create a deadlock.** `LivenessProblemDemo` can leave its two non-daemon threads blocked until the process is terminated. Prefer the bounded detector in `TestConcurrentProgram.testDeadlock()` when demonstrating it.
8. **Parallel processing is not guaranteed to be faster.** Results depend on workload, CPU resources, JVM warm-up and overhead.

