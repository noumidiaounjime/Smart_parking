# Diagramme de classes - SmartParking Connect

Le diagramme présente les entités métier, les services, les accès JDBC et les composants des extensions Threads et Sockets.

```mermaid
classDiagram
    class Main
    class SmartParkingFxApp
    class ParkingSocketClient
    class SocketParkingServer
    class ParkingSocketCommandHandler
    class ThreadPoolExecutor
    class ServerSocket
    class Socket

    class ParkingService
    class StationnementService
    class StatistiqueService

    class Repository {
      <<interface>>
    }
    class ParkingDAO
    class PlaceDAO
    class VehiculeDAO
    class StationnementDAO
    class DatabaseConnection
    class DriverManager
    class Connection
    class PostgreSQL

    class Parking {
      +long id
      +String nom
      +String adresse
      +int capacite
    }
    class Place {
      +long id
      +int numero
      +TypePlace type
      +EtatPlace etat
      +long parkingId
    }
    class Vehicule {
      +long id
      +String immatriculation
      +String proprietaire
      +TypeVehicule type
      +boolean autorisationPmr
    }
    class Stationnement {
      +long id
      +long vehiculeId
      +long placeId
      +LocalDateTime dateEntree
      +LocalDateTime dateSortie
      +BigDecimal montant
      +StatutStationnement statut
    }

    class TypePlace {
      <<enumeration>>
      STANDARD
      ELECTRIQUE
      PMR
    }
    class EtatPlace {
      <<enumeration>>
      LIBRE
      OCCUPEE
      HORS_SERVICE
    }
    class TypeVehicule {
      <<enumeration>>
      ELECTRIQUE
      NON_ELECTRIQUE
    }
    class StatutStationnement {
      <<enumeration>>
      ACTIF
      CLOTURE
    }

    class SupabaseEntreeIntegrationTest
    class ExecutorService
    class CountDownLatch

    Main ..> ParkingService : utilise
    Main ..> StationnementService : utilise
    Main ..> StatistiqueService : utilise
    SmartParkingFxApp ..> ParkingService : utilise
    SmartParkingFxApp ..> StationnementService : utilise
    SmartParkingFxApp ..> StatistiqueService : utilise

    SocketParkingClient ..> Socket : ouvre une connexion
    SocketParkingServer *-- ServerSocket : accepte les clients
    SocketParkingServer *-- ThreadPoolExecutor : traite les clients
    SocketParkingServer *-- ParkingSocketCommandHandler : distribue les commandes
    SocketParkingServer ..> Socket : gere chaque connexion
    ParkingSocketCommandHandler ..> ParkingService : liste les places
    ParkingSocketCommandHandler ..> StationnementService : entrees et sorties

    ParkingService ..> ParkingDAO : utilise
    ParkingService ..> PlaceDAO : utilise
    ParkingService ..> VehiculeDAO : utilise
    ParkingService ..> StationnementDAO : utilise
    StationnementService ..> ParkingDAO : utilise
    StationnementService ..> PlaceDAO : verrouille et met a jour
    StationnementService ..> VehiculeDAO : recherche et verrouille
    StationnementService ..> StationnementDAO : cree et cloture
    StatistiqueService ..> ParkingDAO : lit
    StatistiqueService ..> PlaceDAO : lit
    StatistiqueService ..> StationnementDAO : lit

    ParkingDAO ..|> Repository : implemente
    PlaceDAO ..|> Repository : implemente
    VehiculeDAO ..|> Repository : implemente
    StationnementDAO ..|> Repository : implemente
    ParkingService ..> DatabaseConnection : ouvre une connexion
    StationnementService ..> DatabaseConnection : ouvre une connexion
    StatistiqueService ..> DatabaseConnection : ouvre une connexion
    DatabaseConnection ..> DriverManager : cree la connexion
    ParkingDAO ..> Connection : execute SQL
    PlaceDAO ..> Connection : execute SQL
    VehiculeDAO ..> Connection : execute SQL
    StationnementDAO ..> Connection : execute SQL
    Connection --> PostgreSQL : JDBC

    Parking "1" --> "0..*" Place : contient
    Vehicule "1" --> "0..*" Stationnement : historique
    Place "1" --> "0..*" Stationnement : affectations
    Place --> TypePlace
    Place --> EtatPlace
    Vehicule --> TypeVehicule
    Stationnement --> StatutStationnement

    SupabaseEntreeIntegrationTest ..> ExecutorService : lance des demandes concurrentes
    SupabaseEntreeIntegrationTest ..> CountDownLatch : synchronise leur depart
    SupabaseEntreeIntegrationTest ..> StationnementService : verifie les entrees
```

## Threads et concurrence

Le test d'intégration lance trois demandes d'entrée simultanées pour deux places libres et vérifie que deux véhicules obtiennent des places distinctes, tandis que le troisième est refusé. La sélection utilise un verrou PostgreSQL `FOR UPDATE SKIP LOCKED`, complété par les index uniques partiels sur les stationnements actifs. Un `synchronized` local ne coordonnerait que les threads d'une même JVM, pas les autres processus qui se connectent à la base.

## Sockets

Le client envoie une commande textuelle au serveur TCP. Le serveur confie chaque connexion à son pool de threads ; le gestionnaire appelle les services métier pour `LIST_PLACES`, `ENTER` et `EXIT`. Une connexion transporte une commande et se ferme après la réponse terminée par `END`.
