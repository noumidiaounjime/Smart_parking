# SmartParking Connect

Application Java de gestion de parkings avec interface console et interface graphique JavaFX. La persistance est assurée par PostgreSQL via JDBC.

## Technologies et versions

| Élément | Version / choix |
|---|---|
| Java | JDK 17 minimum ; compilation ciblée Java 17 (`maven.compiler.release`) |
| JavaFX | 21.0.6 (`javafx-controls`) |
| Maven | 3.9+ recommandé |
| SGBD | PostgreSQL ; Supabase fournit l’instance distante. La version serveur n’est pas imposée par le projet. |
| Pilote JDBC | PostgreSQL JDBC 42.7.5 |
| Tests | JUnit Jupiter 5.11.4 |

## Prérequis

- JDK 17 ou supérieur, avec `java` et `javac` accessibles depuis le terminal.
- Maven 3.9 ou supérieur.
- PostgreSQL local ou une instance PostgreSQL accessible (par exemple Supabase).
- Une connexion réseau vers la base pour les opérations nécessitant la persistance.

## Configuration JDBC

La connexion est créée par `DatabaseConnection` avec `DriverManager`. L’application charge automatiquement le fichier `.env` à la racine du projet. Renseignez une seule fois les paramètres de votre base dans ce fichier :

```text
SMARTPARKING_DB_URL=jdbc:postgresql://localhost:5432/smartparking
SMARTPARKING_DB_USER=postgres
SMARTPARKING_DB_PASSWORD=<mot de passe PostgreSQL>
```

Un fichier `.env` vide est créé localement ; `.env.example` donne un exemple à adapter. `.env` est ignoré par Git et ne doit jamais être partagé ou commité. Pour Supabase, remplacez l’URL, l’utilisateur et le mot de passe par les valeurs de connexion de votre projet.

Les variables d’environnement `SMARTPARKING_DB_*` et les propriétés Java `smartparking.db.url`, `smartparking.db.user` et `smartparking.db.password` restent prises en charge. L’ordre de priorité est : propriété Java, variable d’environnement, puis fichier `.env`.

Les scripts PowerShell Supabase lisent également ces valeurs depuis `.env` ; ils ne redemandent donc pas le mot de passe à chaque lancement.

## Création et préparation de la base

Sur une base PostgreSQL vide, exécutez les scripts dans cet ordre :

```powershell
psql -d smartparking -f src\main\resources\db\schema.sql
psql -d smartparking -f src\main\resources\db\data.sql
```

`schema.sql` crée les tables et contraintes. `data.sql` charge des données de démonstration et ne doit être utilisé que sur une base vide.

Pour préparer les scénarios manuels T01–T09, exécutez `src\main\resources\db\test-data.sql` depuis un client PostgreSQL ou le SQL Editor de Supabase. Le script remplace uniquement les fixtures identifiées par le préfixe `PDFTEST-`. Après les essais, `src\main\resources\db\cleanup-test-data.sql` supprime uniquement ces fixtures.

Si la base est déjà initialisée, ne relancez pas `schema.sql` ni `data.sql` : chargez seulement `test-data.sql`.

## Compiler, tester et démarrer

Depuis la racine du projet :

```powershell
# Compiler et exécuter les tests disponibles
mvn clean test

# Démarrer l'application console
mvn exec:java "-Dexec.mainClass=smartparking.app.Main"

# Démarrer l'application JavaFX
mvn javafx:run
```

Les deux interfaces utilisent la même configuration JDBC. La base doit être initialisée avant leur démarrage.

### Tests Supabase

```powershell
# Suite Maven avec les tests d'intégration T01–T10
.\scripts\test-supabase.ps1

# Tests puis lancement de l'interface console
.\scripts\run-supabase.ps1
```

Ces scripts chargent les variables de `.env`. Les tests d’intégration créent un schéma `smartparking_test_*` temporaire, y installent le schéma SQL, puis le suppriment. L’utilisateur PostgreSQL doit donc pouvoir créer et supprimer des schémas. Si les variables JDBC ne sont pas définies, ces tests sont ignorés par `mvn test`.

T10 teste le rollback à l’aide d’un déclencheur temporaire dans ce schéma isolé ; ne créez pas ce déclencheur dans le schéma public.

## Bonus Threads et Sockets

### Test de concurrence

Le test `demandesConcurrentesNeReutilisentJamaisLaMemePlace` lance simultanément trois demandes d’entrée, depuis trois threads, pour deux places libres. Le résultat attendu est deux entrées acceptées sur deux places différentes et une demande refusée faute de place. Il vérifie aussi les sessions et états persistés en base.

Lancer la suite d’intégration qui contient ce test :

```powershell
.\scripts\test-supabase.ps1
```

Le test requiert Supabase et crée son propre schéma temporaire. Sans les variables JDBC, Maven l’ignore. La protection contre les doublons ne repose pas sur `synchronized` : le verrou `SELECT ... FOR UPDATE SKIP LOCKED` et les index uniques partiels sont appliqués par PostgreSQL, donc partagés par les threads et les différents processus connectés à la même base. Un `synchronized` Java ne coordonne que les threads de la même instance JVM.

### Serveur TCP et client Java

Dans un premier terminal, démarrez le serveur (port par défaut `5050`) :

```powershell
mvn exec:java "-Dexec.mainClass=smartparking.socket.SocketParkingServer"
```

Dans un autre terminal, envoyez une commande avec le client Java :

```powershell
mvn exec:java "-Dexec.mainClass=smartparking.socket.SocketParkingClient" "-Dexec.args=127.0.0.1 5050 LIST_PLACES"
mvn exec:java "-Dexec.mainClass=smartparking.socket.SocketParkingClient" "-Dexec.args=127.0.0.1 5050 ENTER AA-101-AA"
mvn exec:java "-Dexec.mainClass=smartparking.socket.SocketParkingClient" "-Dexec.args=127.0.0.1 5050 EXIT AA-101-AA"
```

Le serveur peut recevoir un port différent en argument, par exemple `"-Dexec.args=5051"`. `ENTER` essaie les parkings par ID croissant et choisit le premier où le véhicule peut obtenir une place compatible.

Le protocole est en UTF-8, une commande par connexion TCP :

| Requête | Réponse de succès |
|---|---|
| `LIST_PLACES` | `OK|LIST_PLACES`, puis une ligne `PLACE|parkingId|placeId|numero|type|etat` par place |
| `ENTER <immatriculation>` | `OK|ENTER|sessionId|placeId|parkingId` |
| `EXIT <immatriculation>` | `OK|EXIT|montant` |

Une erreur est renvoyée sous la forme `ERROR|categorie|message` (`BAD_REQUEST`, `BUSINESS`, `DATABASE`, `BUSY` ou `TIMEOUT`). La réponse se termine par `END`; le serveur ferme ensuite la connexion. Le client ferme également son socket après lecture de `END`. Le serveur traite les clients avec un pool de threads borné et refuse explicitement les connexions excédentaires.

## Organisation et décisions techniques

Le [diagramme de classes](docs/diagramme-classes.md) détaille les entités, services, DAO et composants Threads/Sockets.

- **Couches séparées** : modèles et énumérations pour le domaine, DAO pour les accès SQL, services pour les règles métier, puis interfaces console (`Main`) et JavaFX (`SmartParkingFxApp`).
- **JDBC direct, sans ORM** : le projet utilise le pilote PostgreSQL et des DAO ; il n’utilise pas Spring ni d’API HTTP.
- **Transactions métier** : l’entrée et la sortie mettent à jour la session et l’état de la place dans une transaction ; une erreur entraîne un rollback.
- **Intégrité en base** : clés étrangères, contraintes `CHECK`, unicité du numéro de place par parking et index uniques partiels pour limiter à un seul stationnement actif par véhicule ou par place.
- **Affectation des places** : un véhicule électrique privilégie une place électrique puis standard ; un véhicule non électrique cherche une place standard. Une place PMR n’est considérée que pour un véhicule autorisé.
- **Tarification** : 5 DH par heure commencée, avec un minimum d’une heure (donc 5 DH).
- **Statistiques** : l’occupation est le nombre de places à l’état `OCCUPEE` divisé par le nombre total de places, y compris celles `HORS_SERVICE`.
- **Données de test isolées** : les tests d’intégration Supabase utilisent un schéma temporaire ; les scénarios manuels utilisent des enregistrements `PDFTEST-*`.

## Limites connues

- **Pas de pool JDBC** : une connexion est ouverte par `DriverManager` au besoin ; les connexions distantes peuvent donc être lentes ou expirer selon le réseau et le pooler Supabase.
- **Pas de gestionnaire de migrations** : le schéma est livré sous forme de scripts SQL ; les changements de structure doivent être appliqués et versionnés manuellement.
- **Dates sans fuseau stocké** : les colonnes temporelles sont de type `TIMESTAMP` sans fuseau. L’application utilise l’heure locale de la JVM ; les données de démonstration et fixtures utilisent `Africa/Casablanca`. Gardez ces fuseaux cohérents pour éviter des durées ou montants inattendus.
- **Pas d’authentification ni de rôles applicatifs** : l’accès est contrôlé par la configuration de la base et l’application est prévue pour une utilisation locale/de démonstration.
- **Serveur socket de démonstration** : il écoute uniquement sur `127.0.0.1`, sans authentification ni chiffrement TLS ; ne l’exposez pas sur un réseau non fiable.
- **Tests distants dépendants de Supabase** : les tests T01–T10 nécessitent une connexion, des identifiants valides et les droits de création/suppression de schémas. Sans eux, seule la partie locale des tests s’exécute.
