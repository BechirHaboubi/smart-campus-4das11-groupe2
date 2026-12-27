# Smart Campus — 4DAS11-Groupe2

Plateforme universitaire numérique de vie de campus : réservation de salles et de matériel, événements et clubs, annonces officielles, objets perdus et trouvés, et notifications utilisateur.

Projet académique AWD (**4DAS11 — Groupe 2**), année universitaire 2026-2027.

---

## A. Présentation de Smart Campus

Smart Campus unifie cinq domaines fonctionnels au sein d'une **architecture microservices** sécurisée par **Keycloak (OIDC / JWT / PKCE S256)**, orchestrée par **Docker Compose** (14 services) et accessible depuis un portail web **Angular 21** (*Campus Digital*) passant exclusivement par une **API Gateway MVC** unique.

## B. Objectifs du projet académique

- Concevoir et découpler cinq microservices autonomes possédant chacun leur propre base de données (*Database per Service*).
- Mettre en place la découverte dynamique (`Eureka`), la configuration centralisée externe (`Spring Cloud Config Server` avec backend Git) et le routage résilient (`Spring Cloud Gateway` + `Resilience4j`).
- Combiner **communication synchrone** (`OpenFeign` avec propagation JWT) et **communication asynchrone événementielle** (`RabbitMQ` TopicExchange + DLX/DLQ + consommation Python/FastAPI).
- Sécuriser l'ensemble des flux avec **Keycloak** (`SmartCampusRealm`, rôles `STUDENT`, `STAFF`, `ADMIN`).
- Livrer un frontend **Angular 21** moderne, responsive, lazy-loaded et une stack **Docker Compose** reproductible.

## C. Fonctionnalités principales

| Module | Microservice | Fonctionnalités principales |
|---|---|---|
| **Réservations & Ressources** | `ms-reservations` | Catalogue des salles (`ROOM`) et équipements (`EQUIPMENT`), activation/désactivation (`ADMIN`), demandes de réservation (`STAFF`/`ADMIN`), approbation/rejet (`ADMIN`), annulation |
| **Événements & Clubs** | `ms-evenements` | Événements enrichis via OpenFeign (`resourceId`), CRUD événements (`STAFF`/`ADMIN`, suppression `ADMIN`), gestion des clubs, adhésions (`memberships`) et inscriptions (`registrations`) |
| **Annonces** | `ms-annonces` | Publications du campus, détail enrichi via OpenFeign (`eventId`), CRUD selon rôle (`STAFF`/`ADMIN`) |
| **Objets perdus & trouvés** | `ms-objets-perdus` | Déclaration (`LOST`/`FOUND`), filtres par type/statut, correspondances (`matches`), réclamations (`claims`), approbation/rejet et remise (`handover`, `ADMIN`) |
| **Notifications** | `ms-notifications` | Consommation asynchrone RabbitMQ, déduplication `messageId` dans PostgreSQL, consultation propriétaire (`GET /api/notifications`), vue globale `ADMIN` (`?all=true`), marquage comme lu (`PATCH /{id}/read`) |

## D. Architecture microservices

```text
                ┌──────────────────────────┐
                │   Frontend Angular 21    │
                │  http://localhost:4200   │
                │  (PKCE S256 / keycloak-js)│
                └────────────┬─────────────┘
                             │ Authorization: Bearer <JWT>
                             ▼
                ┌──────────────────────────┐
                │     API Gateway MVC      │◄──── Keycloak (:8180)
                │  http://localhost:8090   │      SmartCampusRealm
                │  Resilience4j + CORS     │
                └────────────┬─────────────┘
                             │ Découverte lb:// via Eureka (:8761)
                             │ Config via Config Server Git (:8888)
     ┌──────────────┬────────┴────────┬──────────────┬──────────────┐
     ▼              ▼                 ▼              ▼              ▼
ms-reservations ms-evenements   ms-annonces   ms-objets-perdus ms-notifications
Spring Boot     Spring Boot     Spring Boot   Spring Boot      Python / FastAPI
:8081           :8082           :8083         :8084            :8085
PostgreSQL      MySQL 8         H2 (fichier)  MongoDB 7        PostgreSQL dédié
reservations_db evenements_db   annonces.mv   objets_perdus_db notifications_db
     │              ▲   │             │              │              ▲
     └─ OpenFeign ──┘   └─ OpenFeign ─┘              │              │
                        │                            │              │
                        └────── RabbitMQ (:5672) ────┴──────────────┘
                           TopicExchange: smartcampus.events
                           DLX/DLQ: smartcampus.events.dlx / .dlq
```

Diagramme de conception de l'équipe :

![Architecture globale](Documentation/Diagrams/architecture_globale_v4.png)

Autres diagrammes et supports disponibles dans `Documentation/` :
- `Documentation/Diagrams/` : carte des contextes, diagrammes de classes et de séquence par microservice.
- `Documentation/smart camp Dossier technique de conception.pdf` : dossier technique de conception.
- `Documentation/Presentation/Presentation de Projet Web (3).pptx` : support de présentation.

## E. Technologies utilisées

- **Frontend** : Angular `21.2`, TypeScript `5.9`, `keycloak-js` `26.2`, CSS Design System (*Campus Digital*), Node.js `24` / npm `12`.
- **Backend Java** : Java 17 (`eclipse-temurin:17`), Spring Boot `4.2.0`, Spring Cloud `2025.x` / Config Client `5.1.0`, Eureka, Spring Cloud Gateway Server WebMVC, Resilience4j, OpenFeign, Spring Security OAuth2 Resource Server, Spring Rabbit.
- **Backend Python** : Python `3.12`, FastAPI, Uvicorn, `pika`, `psycopg`, `PyJWT[crypto]`, `py-eureka-client`.
- **Sécurité** : Keycloak `26.3.1` (`SmartCampusRealm`, client public `smart-campus-frontend`).
- **Messaging** : RabbitMQ `3-management` (AMQP `5672`, UI `15672`).
- **Bases de données** : PostgreSQL `17` (2 instances isolées), MySQL `8.0`, MongoDB `7`, H2 (mode fichier).
- **Conteneurisation** : Docker & Docker Compose (14 services, réseau bridge `smartcampus-net`, 4 volumes nommés).

## F. Structure du dépôt

```text
Backend/
  api-gateway/              Passerelle MVC + CORS + Resilience4j + Dockerfile (8090)
  configserver/             Spring Cloud Config Server + Dockerfile (8888)
  eureka-server/            Serveur de découverte Eureka + Dockerfile (8761)
  keycloak/                 Export smartcampus-realm.json (sans utilisateurs ni mots de passe)
  microservices/
    ms-reservations/        Spring Boot / PostgreSQL / RabbitMQ / Dockerfile (8081)
    ms-evenements/          Spring Boot / MySQL / OpenFeign / RabbitMQ / Dockerfile (8082)
    ms-annonces/            Spring Boot / H2 fichier / OpenFeign / RabbitMQ / Dockerfile (8083)
    ms-objets-perdus/       Spring Boot / MongoDB / RabbitMQ / Dockerfile (8084)
    ms-notifications/       Python FastAPI / PostgreSQL / RabbitMQ / Dockerfile (8085)
  docker-compose.yml        Orchestration des 14 services
  .env.example              Modèle des variables d'environnement (sans secrets)
Frontend/                   Application Angular 21 (Campus Digital, port 4200)
Documentation/              Diagrammes, captures de validation, guide Docker/livraison
```

## G. Communication synchrone (OpenFeign)

Deux intégrations synchrones résolues via **Eureka**, avec propagation automatique du header JWT `Authorization: Bearer` et gestion explicite des erreurs `401` / `403` / `404` :

| Appelant | Cible | Client Feign | Route appelée | Usage métier |
|---|---|---|---|---|
| `ms-evenements` | `ms-reservations` | `ReservationsClient` | `GET /api/resources/{id}` | Validation de la ressource lors de la création/mise à jour d'un événement et enrichissement sur `GET /api/events/{id}` |
| `ms-annonces` | `ms-evenements` | `EventsClient` | `GET /api/events/{id}` | Validation de l'événement lors de la création/mise à jour d'une annonce et enrichissement sur `GET /api/contents/{id}/details` |

## H. Communication asynchrone (RabbitMQ)

- **Exchange principal** : `smartcampus.events` (`topic`, durable).
- **Dead Letter Exchange / Queue** : `smartcampus.events.dlx` (`direct`, durable) → `smartcampus.events.dlq` (durable).
- **Routing keys** : `reservation.approved`, `reservation.rejected`, `event.published`, `event.cancelled`, `content.created`, `item.match-proposed`, `claim.approved`.
- **Queues dédiées** (1 consommateur dédié chacune) :
  - `reservations.events.queue` (`ms-reservations`)
  - `evenements.reservations.queue` (`ms-evenements`)
  - `evenements.annonces.queue` (`ms-evenements`)
  - `annonces.audit.queue` (`ms-annonces`)
  - `notifications.events.queue` (`ms-notifications` — persistance atomique + déduplication `processed_messages` sur `message_id`)
- **Règle métier vérifiée** : `EventService.create()` ne publie `EventPublished` que lorsque le statut de l'événement est `PUBLISHED`.

## I. Sécurité Keycloak / JWT / rôles

- **Realm** : `SmartCampusRealm` (`http://localhost:8180/realms/SmartCampusRealm`).
- **Issuer JWT (externe & validé)** : `http://localhost:8180/realms/SmartCampusRealm`.
- **JWKS interne Docker** : `http://keycloak:8080/realms/SmartCampusRealm/protocol/openid-connect/certs`.
- **Client Angular** : `smart-campus-frontend` (`publicClient=true`, `standardFlowEnabled=true`, `directAccessGrantsEnabled=false`, `pkce.code.challenge.method=S256`, `redirectUris=http://localhost:4200/*`, `webOrigins=http://localhost:4200`).
- **Rôles métier** (`realm_access.roles`) : `STUDENT`, `STAFF`, `ADMIN`.
- **Restrictions principales côté backend** :
  - `ms-reservations` : gestion `/api/resources/**` et `approve`/`reject` réservés à `ADMIN` ; `POST`/`DELETE /api/reservations/**` pour `STAFF`/`ADMIN`.
  - `ms-evenements` : `POST`/`PUT /api/events/**` pour `STAFF`/`ADMIN` ; `DELETE /api/events/**` et `PUT`/`DELETE /api/clubs/**` pour `ADMIN`.
  - `ms-annonces` : `POST`/`PUT`/`DELETE /api/contents/**` pour `STAFF`/`ADMIN`.
  - `ms-objets-perdus` : `handover` (`POST`/`DELETE`), `approve`/`reject` des réclamations et suppressions réservés à `ADMIN`.
  - `ms-notifications` : accès/marquage propriétaire (`recipient_id == sub`) ou `ADMIN` (`?all=true`).
- **CORS Gateway** : origine autorisée `http://localhost:4200`, headers `Authorization`, `Content-Type`, `Idempotency-Key`.

## J. Config Server Git et dépôt séparé

- **Serveur** : `config-server` (`8888`), profil actif par défaut `git` (`CONFIG_SERVER_PROFILE=git`).
- **Dépôt Git de configuration** : <https://github.com/BechirHaboubi/smart-campus-config-repo.git> (branche `main`).
- **Profils** : `default` (développement local Windows) et `docker` (URLs internes Docker `eureka-server`, `rabbitmq`, `keycloak`, `postgres`, `postgres-notifications`, `mysql`, `mongodb`).
- **Note `api-gateway`** : dans Docker Compose, `api-gateway` démarre avec `--spring.config.name=docker-override --spring.application.name=api-gateway --spring.config.import=configserver:http://config-server:8888` pour éviter le chargement additif de `http://localhost:8888`.
- **Note `ms-notifications`** : `main.py` parcourt `propertySources` en ordre inverse afin que le profil `docker` prime sur `default`.

## K. Bases de données par microservice

| Microservice | Technologie | Base / Fichier | Conteneur Docker | Volume / Persistance |
|---|---|---|---|---|
| `ms-reservations` | PostgreSQL 17 | `reservations_db` | `postgres-reservations` | `postgres_reservations_data` |
| `ms-evenements` | MySQL 8.0 | `evenements_db` | `mysql-evenements` | `./data/mysql` (bind mount) |
| `ms-annonces` | H2 (fichier) | `/data/annonces/annonces.mv.db` | `ms-annonces` | `./data/annonces` (bind mount) |
| `ms-objets-perdus` | MongoDB 7 | `objets_perdus_db` | `mongodb-objets-perdus` | `mongo_objets_perdus_data` |
| `ms-notifications` | PostgreSQL 17 (dédiée) | `notifications_db` | `postgres-notifications` | `postgres_notifications_data` |

Aucune base n'est partagée entre deux microservices (`reservations_db` et `notifications_db` sont deux conteneurs distincts).

## L. Frontend Angular et navigation

- **Emplacement** : `Frontend/` (Angular `21.2`, standalone, lazy loading sur les 5 routes métier).
- **Page publique** (`/`, non authentifié) : présentation Smart Campus, 5 services, avantages, bouton **Se connecter** — aucune donnée métier exposée avant connexion.
- **Espace authentifié** : sidebar responsive bleu nuit (`#14213D`), header avec avatar/rôle/badge de notifications/déconnexion, tableau de bord réel (`/`), et 5 modules lazy-loaded :
  - `/reservations` — Ressources & Réservations
  - `/events` — Événements, Clubs, Adhésions & Inscriptions
  - `/contents` — Annonces
  - `/items` — Objets perdus, Matches, Réclamations & Remises
  - `/notifications` — Notifications utilisateur (+ option `ADMIN` `?all=true`)
  - `/unauthorized` — Page `403`
- **Sécurité frontend** : `keycloak-js` (`PKCE S256`), aucun `client_secret`, aucun mot de passe ni JWT stocké dans `localStorage` ou `sessionStorage`, intercepteur `Bearer` limité à `http://localhost:8090`.

## M. Prérequis d'installation

- **Docker Desktop** (Docker Engine + Compose v2)
- **Node.js 20+** (testé avec `v24.22.3`, npm `12.2.3`)
- **Git**
- *(Développement local hors Docker uniquement)* : Java 17, Maven (ou `./mvnw`), Python 3.12, PostgreSQL 17, MySQL 8, MongoDB 7, RabbitMQ.

## N. Configuration des variables d'environnement

1. Copier le modèle (jamais versionné) :
   ```powershell
   Copy-Item Backend/.env.example Backend/.env
   ```
2. Renseigner des mots de passe locaux robustes dans `Backend/.env` (sans remplacer de secrets existants si un environnement est déjà initialisé) :
   - `KC_BOOTSTRAP_ADMIN_USERNAME`, `KC_BOOTSTRAP_ADMIN_PASSWORD`
   - `RABBITMQ_USER`, `RABBITMQ_PASSWORD`
   - `RESERVATIONS_DB_USER`, `RESERVATIONS_DB_PASSWORD`
   - `NOTIFICATIONS_DB_NAME=notifications_db`, `NOTIFICATIONS_DB_USER`, `NOTIFICATIONS_DB_PASSWORD`
   - `MYSQL_ROOT_PASSWORD`, `MYSQL_ALLOW_EMPTY_PASSWORD=no`, `EVENTS_DB_USER=root`, `EVENTS_DB_PASSWORD` (identique à `MYSQL_ROOT_PASSWORD`)
   - `ANNONCES_DB_USER=sa`, `ANNONCES_DB_PASSWORD=`
   - `CONFIG_SERVER_PROFILE=git`, `CONFIG_REPO_URI=https://github.com/BechirHaboubi/smart-campus-config-repo.git`

`Backend/.env` est ignoré par Git (`*.env`). Ne jamais commiter ni partager ce fichier.

## O. Démarrage avec Docker Compose

Voir le guide détaillé dans [Documentation/DOCKER_AND_DELIVERY.md](Documentation/DOCKER_AND_DELIVERY.md).

```powershell
# 1. Valider la configuration Compose
docker compose -f Backend/docker-compose.yml --env-file Backend/.env config --quiet

# 2. Construire et démarrer les 14 services (démarrage ordonné via healthchecks)
docker compose -f Backend/docker-compose.yml --env-file Backend/.env up -d --build

# 3. Vérifier l'état des conteneurs
docker compose -f Backend/docker-compose.yml --env-file Backend/.env ps

# 4. Démarrer le frontend Angular (terminal séparé)
npm --prefix Frontend install
npm --prefix Frontend start
```

> **Important (nouveau clone)** : les données Keycloak locales (`Backend/data/keycloak`) ne sont pas versionnées. Un premier démarrage importe automatiquement la structure de `Backend/keycloak/smartcampus-realm.json` (realm, rôles, clients `smart-campus-frontend` et `smart-campus-test`), mais **aucun utilisateur de test** : il faut créer vos propres utilisateurs dans la console Keycloak (`http://localhost:8180`).

## P. Démarrage local pour développement

1. Démarrer les bases locales (`PostgreSQL`, `MySQL`, `MongoDB`), `RabbitMQ` et `Keycloak` (`8180`).
2. Démarrer `Backend/eureka-server` (`8761`) puis `Backend/configserver` (`8888`).
3. Démarrer les microservices sous `Backend/microservices/` (`ms-reservations`, `ms-evenements`, `ms-annonces`, `ms-objets-perdus`) avec `./mvnw spring-boot:run`.
4. Démarrer FastAPI dans `Backend/microservices/ms-notifications` avec `uvicorn main:app --host 0.0.0.0 --port 8085`.
5. Démarrer `Backend/api-gateway` (`8090`).
6. Démarrer Angular : `npm --prefix Frontend start` (`4200`).

*(Note : ne pas lancer simultanément les services Windows et Docker sur les mêmes ports hôtes.)*

## Q. URLs et ports utiles

| Service | URL / Port | Remarque |
|---|---|---|
| Frontend Angular | `http://localhost:4200` | Portail Campus Digital |
| API Gateway | `http://localhost:8090` | Point d'entrée unique des API métier |
| Santé Gateway | `http://localhost:8090/actuator/health` | `status: UP`, `discoveryComposite`, `clientConfigServer` |
| Eureka Dashboard | `http://localhost:8761` | 6/6 applications enregistrées |
| Config Server | `http://localhost:8888` | `/api-gateway/docker`, `/ms-notifications/docker`, etc. |
| Keycloak | `http://localhost:8180` | Console admin + realm `SmartCampusRealm` |
| RabbitMQ UI | `http://localhost:15672` | Broker AMQP sur `5672` |
| `ms-reservations` | `http://localhost:8081` | PostgreSQL `reservations_db` |
| `ms-evenements` | `http://localhost:8082` | MySQL `evenements_db` (hôte `3306`) |
| `ms-annonces` | `http://localhost:8083` | H2 fichier (`./data/annonces`) |
| `ms-objets-perdus` | `http://localhost:8084` | MongoDB `objets_perdus_db` |
| `ms-notifications` | `http://localhost:8085/health` | FastAPI + PostgreSQL `notifications_db` |

## R. Tests et validations réalisés

| Domaine | Statut | Détails factuels |
|---|---|---|
| Compilation Java (7 modules) | **VALIDÉ** | Images Docker Java construites (`smartcampus/*:1.0`) |
| Build Angular 21 (`npm run build`) | **VALIDÉ** | `0` erreur, `0` avertissement (`350.02 kB` initial, 5 chunks lazy-loaded) |
| Docker Compose (14/14 services) | **VALIDÉ** | Tous les conteneurs actifs et sains (`healthy`) |
| Eureka (6/6 applications `UP`) | **VALIDÉ** | `API-GATEWAY`, `MS-RESERVATIONS`, `MS-EVENEMENTS`, `MS-ANNONCES`, `MS-OBJETS-PERDUS`, `MS-NOTIFICATIONS` |
| Config Server Git (`ccc77ba`) | **VALIDÉ** | Profil `docker` chargé depuis `smart-campus-config-repo` |
| JWT Keycloak & RBAC (`401`/`200`/`403`) | **VALIDÉ** | Vérifiés via API Gateway avec JWT réels (`ADMIN` / `STUDENT`) |
| OpenFeign (`ms-evenements → ms-reservations`, `ms-annonces → ms-evenements`) | **VALIDÉ** | Enrichissement `200`, propagation JWT et erreurs `404` vérifiés |
| RabbitMQ → FastAPI → PostgreSQL | **VALIDÉ** | 5 queues dédiées (`consumers=1`, `messages=0`), déduplication `messageId` (`1`/`1`), rejet invalide vers DLQ |
| Notifications (propriétaire / `403` / `404` / `?all=true`) | **VALIDÉ** | Vérifiées via Gateway avec JWT réels puis données de test nettoyées |
| Auth Angular PKCE S256 & CORS | **VALIDÉ** | Redirection PKCE vérifiée, connexion manuelle et `/api/notifications/ping` validés par le développeur |
| Rendu public, mobile (`390px`) & `/unauthorized` | **VALIDÉ** | 0 erreur console, 0 débordement horizontal, aucune donnée métier avant connexion |
| Parcours formulaires CRUD complets dans le navigateur | **PARTIELLEMENT VALIDÉ** | Contrats `GET` vérifiés à `200` (`ADMIN`/`STUDENT`) ; soumission interactive de chaque formulaire UI à tester manuellement |
| Publication Docker Hub | **NON TESTÉ** | Images construites localement uniquement (aucun push effectué) |

Captures historiques de validation (Eureka, fallbacks, routes protégées, load balancing) :

![Tableau de bord Eureka](Documentation/all%20_eurika_conf.png)
![Fallbacks directs - 4 services](Documentation/01.1-fallbacks-directs-5-services.png)
![Fallbacks directs - Notifications](Documentation/01.2-fallbacks-directs-5-services.png)
![Routes protégées - 200 OK](Documentation/02.1-routes-protegees-etat-actuel.png)
![Routes protégées - fallback](Documentation/02.2-routes-protegees-etat-actuel.png)
![Load balancing - partie 1](Documentation/1.load-balancing-global-microservices.png)
![Load balancing - partie 2](Documentation/2.load-balancing-global-microservices.png)

## S. Limitations connues

- **Notifications REST (pas de WebSocket/SSE)** : le rafraîchissement s'effectue à la demande ou au chargement de la page.
- **Images Docker locales** : aucun push Docker Hub n'a été effectué ; le clone requiert un build local (`--build`).
- **Export Keycloak sans utilisateurs** : `smartcampus-realm.json` ne contient ni utilisateurs ni mots de passe.
- **Droits `ms-evenements`** : `POST /api/clubs`, `/api/memberships/**` et `/api/registrations/**` acceptent tout utilisateur authentifié côté backend.
- **Fichiers de config suivis historiquement** : trois fichiers sous `Backend/configserver/src/main/resources/config/` contiennent des valeurs littérales non-placeholder pour des mots de passe de développement (à externaliser ultérieurement via variables d'environnement — voir rapport de sécurité).

## T. Organisation du travail en équipe

| Membre | Périmètre | Technologie |
|---|---|---|
| Bechir | `ms-reservations` (+ intégration DevOps/Keycloak/Docker/Frontend) | Spring Boot / PostgreSQL |
| Dhia | `ms-evenements` | Spring Boot / MySQL |
| Yassine | `ms-annonces` | Spring Boot / H2 |
| Chadha | `ms-objets-perdus` | Spring Boot / MongoDB |
| Toute l'équipe | `ms-notifications` (service commun) | Python / FastAPI / PostgreSQL |

## U. Dépôts GitHub

- **Dépôt principal** : <https://github.com/BechirHaboubi/smart-campus-4das11-groupe2.git>
- **Dépôt de configuration (Config Server Git)** : <https://github.com/BechirHaboubi/smart-campus-config-repo.git>

## V. Arrêter et redémarrer proprement le projet

```powershell
# Arrêter les conteneurs SANS supprimer les volumes ni les données
docker compose -f Backend/docker-compose.yml --env-file Backend/.env stop

# Ou retirer les conteneurs en préservant tous les volumes persistants
docker compose -f Backend/docker-compose.yml --env-file Backend/.env down

# Redémarrer sans reconstruire les images
docker compose -f Backend/docker-compose.yml --env-file Backend/.env up -d
```

> **Ne jamais exécuter `docker compose down -v`** sur un environnement contenant des données à conserver (cette option détruit les volumes nommés PostgreSQL, MongoDB et RabbitMQ).
