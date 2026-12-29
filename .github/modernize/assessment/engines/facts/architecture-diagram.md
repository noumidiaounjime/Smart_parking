# Architecture Diagram

SmartParking Connect is a Java desktop application with console and JavaFX interfaces, an optional local TCP server, and PostgreSQL persistence through JDBC.

## Application Architecture

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart TD
    subgraph Presentation["Presentation"]
        Console["Console interface"]
        FxUi["JavaFX interface"]
        TcpClient["TCP client"]
    end
    subgraph Communication["TCP communication"]
        TcpServer["Socket server"]
        WorkerPool["Bounded thread pool"]
        CommandHandler["Command handler"]
    end
    subgraph Business["Business logic"]
        ParkingService["Parking services"]
    end
    subgraph Persistence["Persistence"]
        DaoLayer["JDBC DAOs"]
        JdbcConnection["Database connection"]
        Postgres[("PostgreSQL")]
    end

    Console -->|"calls"| ParkingService
    FxUi -->|"calls"| ParkingService
    TcpClient -->|"sends text commands"| TcpServer
    TcpServer -->|"dispatches clients"| WorkerPool
    WorkerPool -->|"runs requests"| CommandHandler
    CommandHandler -->|"uses"| ParkingService
    ParkingService -->|"uses"| DaoLayer
    ParkingService -->|"opens connections"| JdbcConnection
    DaoLayer -->|"executes SQL"| Postgres
    JdbcConnection -->|"uses JDBC driver"| Postgres
```

### Technology Stack Summary

| Layer | Technology | Version | Purpose |
|---|---|---|---|
| Language | Java | 17 target | Application and business logic |
| Desktop UI | JavaFX Controls | 21.0.6 | Graphical interface |
| Build | Maven | 3.9+ recommended | Build, tests, application launch |
| Communication | Java TCP sockets | JDK 17 | Optional local client-server protocol |
| Concurrency | `ThreadPoolExecutor` | JDK 17 | Bounded handling of socket clients |
| Data access | JDBC PostgreSQL driver | 42.7.5 | SQL persistence |
| Database | PostgreSQL / Supabase | Server version not pinned | Parking and session records |
| Tests | JUnit Jupiter | 5.11.4 | Unit and integration tests |

### Data Storage & External Services

PostgreSQL stores parkings, places, vehicles, and parking sessions. Supabase is an optional remote PostgreSQL provider. The application has no cache, message broker, or HTTP service integration.

### Key Architectural Decisions

- The application uses direct JDBC and DAO classes rather than an ORM.
- Entry and exit operations are transactional; PostgreSQL row locks and unique indexes protect concurrent assignments across JVM processes.
- The optional TCP server binds to loopback and uses a bounded worker pool; it is intended for local demonstration, not public exposure.

## Component Relationships

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart LR
    subgraph cPresentation["Presentation"]
        cConsole["Main"]
        cFx["SmartParkingFxApp"]
        cClient["SocketParkingClient"]
    end
    subgraph cCommunication["TCP communication"]
        cServer["SocketParkingServer"]
        cWorkers["ThreadPoolExecutor"]
        cHandler["ParkingSocketCommandHandler"]
    end
    subgraph cBusiness["Business logic"]
        cParkingSvc["ParkingService"]
        cSessionSvc["StationnementService"]
        cStatsSvc["StatistiqueService"]
    end
    subgraph cDataAccess["Data access"]
        cParkingDao["ParkingDAO"]
        cPlaceDao["PlaceDAO"]
        cVehicleDao["VehiculeDAO"]
        cSessionDao["StationnementDAO"]
        cConnection["DatabaseConnection"]
        cDatabase[("PostgreSQL")]
    end

    cConsole -->|"calls"| cParkingSvc
    cConsole -->|"calls"| cSessionSvc
    cConsole -->|"calls"| cStatsSvc
    cFx -->|"calls"| cParkingSvc
    cFx -->|"calls"| cSessionSvc
    cFx -->|"calls"| cStatsSvc
    cClient -->|"connects by TCP"| cServer
    cServer -->|"submits client tasks"| cWorkers
    cWorkers -->|"dispatches commands"| cHandler
    cHandler -->|"lists places"| cParkingSvc
    cHandler -->|"records entry and exit"| cSessionSvc
    cParkingSvc -->|"queries"| cParkingDao
    cParkingSvc -->|"queries"| cPlaceDao
    cParkingSvc -->|"queries"| cVehicleDao
    cSessionSvc -->|"locks and updates"| cPlaceDao
    cSessionSvc -->|"records sessions"| cSessionDao
    cStatsSvc -->|"reads"| cSessionDao
    cParkingSvc -->|"opens JDBC"| cConnection
    cSessionSvc -->|"opens JDBC"| cConnection
    cStatsSvc -->|"opens JDBC"| cConnection
    cParkingDao -->|"SQL"| cDatabase
    cPlaceDao -->|"SQL with row locks"| cDatabase
    cVehicleDao -->|"SQL"| cDatabase
    cSessionDao -->|"SQL"| cDatabase
    cConnection -->|"PostgreSQL driver"| cDatabase
```

### Component Inventory

| Component | Layer | Type | Responsibility |
|---|---|---|---|
| `Main` | Presentation | Console application | Runs the interactive menu |
| `SmartParkingFxApp` | Presentation | JavaFX application | Displays the graphical interface |
| `SocketParkingClient` | Presentation | TCP client | Sends one text command and displays its response |
| `SocketParkingServer` | Communication | TCP server | Accepts clients and closes each connection after its response |
| `ThreadPoolExecutor` | Communication | Concurrency component | Runs socket client requests with bounded workers and queue |
| `ParkingSocketCommandHandler` | Communication | Command handler | Maps `LIST_PLACES`, `ENTER`, and `EXIT` to services |
| `ParkingService` | Business logic | Service | Manages parkings, places, and vehicles |
| `StationnementService` | Business logic | Transactional service | Assigns places and records entries and exits |
| `StatistiqueService` | Business logic | Service | Calculates parking statistics |
| `ParkingDAO`, `PlaceDAO`, `VehiculeDAO`, `StationnementDAO` | Data access | JDBC DAOs | Execute database reads and updates |
| `DatabaseConnection` | Data access | JDBC configuration | Opens connections from system properties or environment variables |
| PostgreSQL | Persistence | Relational database | Persists application data and enforces constraints |
