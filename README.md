# Smart Campus

Plateforme de vie de campus : réservation de salles et de matériel, événements de clubs et de
l'établissement, annonces et blog, objets perdus, et notifications.

Projet AWD (4DAS11, groupe 2), année universitaire 2026-2027 · **Validation : Architecture microservices, API Gateway, Load Balancing & Résilience**.

## Équipe

| Membre | Microservice | Technologie | Base de données |
|---|---|---|---|
| Bechir | `ms-reservations` | Spring Boot | PostgreSQL (`reservations_db`) |
| Dhia | `ms-evenements` | Spring Boot | MySQL (`evenements_db`) |
| Yassine | `ms-annonces` | Spring Boot | H2 (fichier `./data/annonces`) |
| Chadha | `ms-objets-perdus` | Spring Boot | MongoDB (`objets_perdus_db`) |
| Toute l'équipe | `ms-notifications` (commun) | FastAPI (Python / Uvicorn) | — *(service temps réel / notifications)* |

## Architecture

![Architecture globale](Documentation/Diagrams/architecture_globale_v4.png)

### Composants implémentés

| Composant | Responsabilité | Port principal | Port secondaire (LB) |
|---|---|---|---|
| `eureka-server` | Découverte et registre des services | `8761` | — |
| `api-gateway` | Point d'entrée unique, routage dynamique (`lb://`), Circuit Breaker & fallbacks | `8090` | — |
| `ms-reservations` | Salles, matériel, réservations | `8081` | `8181` |
| `ms-evenements` | Clubs, adhésions, événements, inscriptions | `8082` | `8182` |
| `ms-annonces` | Annonces et articles de blog | `8083` | `8183` |
| `ms-objets-perdus` | Objets perdus et trouvés, réclamations, correspondance | `8084` | `8184` |
| `ms-notifications` | Notifications individuelles et alertes (FastAPI + client Eureka) | `8085` | `8185` |

Chaque microservice possède sa propre base de données ; aucune base n'est partagée.

> **Briques prévues dans l'architecture cible (en cours d'intégration) :** `config-server` (`8888`), `Keycloak` (`8180`, authentification JWT & rôles `STUDENT` / `STAFF` / `ADMIN`), `RabbitMQ` (`5672` / `15672`) et conteneurisation Docker Compose.

## Nouveautés de cette validation (Découverte, Routage, Résilience & Load Balancing)

### 1. Enregistrement et découverte des services (Eureka Server)

Tous les microservices (Spring Boot via `spring-cloud-starter-netflix-eureka-client` et FastAPI via `py-eureka-client`) ainsi que `api-gateway` s'enregistrent auprès d'`eureka-server` (`http://localhost:8761`).

![Tableau de bord Eureka avec les instances enregistrées](Documentation/all%20_eurika_conf.png)

### 2. Routage API Gateway & Circuit Breakers (Resilience4j)

La passerelle `api-gateway` (`http://localhost:8090`) expose des routes dynamiques basées sur la découverte Eureka (`lb://<service-id>`), chacune protégée par un **Circuit Breaker Resilience4j** (fenêtre `COUNT_BASED` de 4 appels, seuil d'échec à 50 %, attente de 10 s en état `OPEN`, `TimeLimiter` à 5 s) et associée à un contrôleur de repli (`FallbackController`) renvoyant une réponse JSON `503 Service Unavailable`.

| Route ID | Préfixes de chemin | Cible Load-Balanced | Circuit Breaker | Fallback URI |
|---|---|---|---|---|
| `ms-reservations` | `/api/resources/**`, `/api/reservations/**` | `lb://ms-reservations` | `reservationsCircuitBreaker` | `forward:/fallback/reservations` |
| `ms-evenements` | `/api/clubs/**`, `/api/memberships/**`, `/api/events/**`, `/api/registrations/**` | `lb://ms-evenements` | `eventsCircuitBreaker` | `forward:/fallback/events` |
| `ms-annonces` | `/api/contents/**` | `lb://ms-annonces` | `contentsCircuitBreaker` | `forward:/fallback/contents` |
| `ms-objets-perdus` | `/api/items/**`, `/api/claims/**`,`/api/matches/**`  | `lb://ms-objets-perdus` | `itemsCircuitBreaker` | `forward:/fallback/items` |
| `ms-notifications` | `/api/notifications/**` | `lb://ms-notifications` | `notificationsCircuitBreaker` | `forward:/fallback/notifications` |
| `objets-perdus-docs` | `/objets-perdus/v3/api-docs/**` | `lb://ms-objets-perdus` | — *(StripPrefix=1)* | — |

#### Vérification des endpoints de fallback directs (`503 Service Unavailable`)

Test direct des 5 routes `/fallback/*` exposées par `FallbackController` :

![Fallbacks directs - Reservations, Evenements, Annonces et Objets perdus](Documentation/01.1-fallbacks-directs-5-services.png)

![Fallbacks directs - Notifications](Documentation/01.2-fallbacks-directs-5-services.png)

#### Vérification des routes protégées via la Gateway (état nominal & bascule fallback)

Appels sur `http://localhost:8090/api/.../ping` montrant les réponses `200 OK` des services actifs (`ms-evenements`, `ms-objets-perdus`, `ms-notifications`) et l'activation automatique du fallback `503` lorsque `ms-annonces` est indisponible :

![Routes protégées - Services disponibles (200 OK)](Documentation/02.1-routes-protegees-etat-actuel.png)

![Routes protégées - Notifications UP et fallback ms-annonces (503)](Documentation/02.2-routes-protegees-etat-actuel.png)

### 3. Load Balancing global multi-instances

Chaque microservice peut être exécuté sur deux ports simultanés (`808x` et `818x`). Grâce aux URIs `lb://` et à Spring Cloud LoadBalancer, `api-gateway` répartit les requêtes entre les instances disponibles enregistrées dans Eureka (observé via le champ `instancePort` retourné par `/ping`).

![Load balancing global - Reservations, Evenements et Annonces](Documentation/1.load-balancing-global-microservices.png)

![Load balancing global - Objets perdus et Notifications](Documentation/2.load-balancing-global-microservices.png)

### 4. Serveur de configuration centralisée (Spring Cloud Config)

Un config-server (port 8888) centralise les propriétés partagées de tous les microservices
(datasource, Eureka, etc.). Chaque microservice charge sa configuration au démarrage via
`spring.config.import=optional:configserver:http://localhost:8888`.

Vérification des configurations servies :
- http://localhost:8888/ms-annonces/default
- http://localhost:8888/ms-reservations/default
- http://localhost:8888/ms-evenements/default
- http://localhost:8888/ms-objets-perdus/default
- http://localhost:8888/ms-notifications/default

## Lancement (développement)

1. **Démarrer les bases de données locales** : PostgreSQL (`5432`, base `reservations_db`), MySQL (`3306`, base `evenements_db`) et MongoDB (`27017`, base `objets_perdus_db`). H2 en mode fichier (`./data/annonces`, `AUTO_SERVER=TRUE`) est embarquée dans `ms-annonces`.
2.**Démarrer le serveur de configuration**(`config-server` sur `8888`) :
 ```bash
   cd Backend/config-server && ./mvnw spring-boot:run
 ```
3. **Démarrer le serveur de découverte** (`eureka-server` sur `8761`) :
   ```bash
   cd Backend/eureka-server && ./mvnw spring-boot:run
   ```
4. **Démarrer les microservices Spring Boot** (`ms-reservations`, `ms-evenements`, `ms-annonces`, `ms-objets-perdus`) :
   ```bash
   cd Backend/microservices/<microservice> && ./mvnw spring-boot:run
   ```
   *(Pour tester le load balancing avec une seconde instance : `./mvnw spring-boot:run -Dspring-boot.run.arguments="--server.port=818x"`)*
5. **Démarrer le microservice FastAPI** (`ms-notifications` sur `8085`) :
   ```bash
   cd Backend/ms-notifications && uvicorn main:app --host 0.0.0.0 --port 8085
   ```
   *(Pour une seconde instance, définir `SERVER_PORT=8185` avant le lancement)*
6. **Démarrer l'API Gateway** (`api-gateway` sur `8090`) :
   ```bash
   cd Backend/api-gateway && ./mvnw spring-boot:run
   ```
7. **Vérifier** :
   - Tableau de bord Eureka : http://localhost:8761
   - Santé & Circuit Breakers Gateway : http://localhost:8090/actuator/health et http://localhost:8090/actuator/circuitbreakers
   - Santé des services : `http://localhost:<port>/actuator/health` (Spring Boot) ou `http://localhost:8085/health` (FastAPI)

## Organisation

- Suivi des tâches : GitHub Projects (voir l'onglet *Projects* du dépôt).
- Branches : `main` (stable) et `feature/<service>-<sujet>` ; fusion par Pull Request.
- Chaque membre commite son propre microservice depuis son compte.

## Structure du dépôt

```
Backend/
  eureka-server/    registre de services Netflix Eureka (port 8761)
  api-gateway/      passerelle Spring Cloud Gateway + Resilience4j (port 8090)
  config-server/    serveur de configuration Spring Cloud Config (port 8888)
  microservices/
     ms-reservations/  microservice Réservations - Spring Boot / PostgreSQL (port 8081)
     ms-evenements/    microservice Événements & Clubs - Spring Boot / MySQL (port 8082)
     ms-annonces/      microservice Annonces - Spring Boot / H2 fichier (port 8083)
     ms-objets-perdus/ microservice Objets perdus - Spring Boot / MongoDB (port 8084)
     ms-notifications/ microservice Notifications - Python FastAPI (port 8085)
Frontend/           application cliente
data/               fichiers locaux de base H2 (ms-annonces)
Documentation/
  Diagrams/         architecture (architecture_globale_v4.png), cas d'utilisation, classes, séquences
  Presentation/     support de présentation
  *.png             captures de validation (Eureka, fallbacks, routes protégées, load balancing)
  smart camp Dossier technique de conception.pdf
```
