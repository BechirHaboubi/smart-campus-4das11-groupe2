# Documentation Docker & Livraison — Smart Campus 4DAS11-Groupe2

## 1. Architecture Docker Compose (`Backend/docker-compose.yml`)

Le fichier `Backend/docker-compose.yml` orchestre **14 services** sur un réseau bridge interne **`smartcampus-net`** (nom effectif Compose : `backend_smartcampus-net`). Les communications inter-conteneurs utilisent exclusivement les noms DNS de services Docker (jamais `localhost`).

| Service Compose | Conteneur | Image | Port hôte → conteneur | Rôle | Healthcheck |
|---|---|---|---|---|---|
| `eureka-server` | `eureka-server` | `smartcampus/eureka-server:1.0` | `8761:8761` | Registre de services | `GET /actuator/health` |
| `config-server` | `config-server` | `smartcampus/configserver:1.0` | `8888:8888` | Config Server Git | `GET /actuator/health` |
| `rabbitmq` | `rabbitmq` | `rabbitmq:3-management` | `5672:5672`, `15672:15672` | Broker AMQP + UI | `rabbitmq-diagnostics ping` |
| `keycloak` | `keycloak` | `quay.io/keycloak/keycloak:26.3.1` | `8180:8080` | IAM OIDC / JWT (`SmartCampusRealm`) | — (`restart: always`) |
| `postgres` | `postgres-reservations` | `postgres:17` | interne `5432` | Base `reservations_db` | `pg_isready` |
| `postgres-notifications` | `postgres-notifications` | `postgres:17` | interne `5432` | Base dédiée `notifications_db` | `pg_isready` |
| `mysql` | `mysql-evenements` | `mysql:8.0` | `3306:3306` | Base `evenements_db` | `mysqladmin ping` |
| `mongodb` | `mongodb-objets-perdus` | `mongo:7` | interne `27017` | Base `objets_perdus_db` | `mongosh ping` |
| `ms-reservations` | `ms-reservations` | `smartcampus/ms-reservations:1.0` | `8081:8081` | Réservations & ressources | — |
| `ms-evenements` | `ms-evenements` | `smartcampus/ms-evenements:1.0` | `8082:8082` | Événements & clubs | — |
| `ms-annonces` | `ms-annonces` | `smartcampus/ms-annonces:1.0` | `8083:8083` | Annonces (H2 fichier) | — |
| `ms-objets-perdus` | `ms-objets-perdus` | `smartcampus/ms-objets-perdus:1.0` | `8084:8084` | Objets perdus | — |
| `ms-notifications` | `ms-notifications` | `smartcampus/ms-notifications:1.0` | `8085:8085` | FastAPI + RabbitMQ consumer | `GET /health` |
| `api-gateway` | `api-gateway` | `smartcampus/api-gateway:1.0` | `8090:8090` | Passerelle MVC + CORS + Resilience4j | — |

### Volumes persistants

- **Volumes nommés Docker** : `rabbitmq_data`, `postgres_reservations_data`, `postgres_notifications_data`, `mongo_objets_perdus_data`.
- **Bind mounts locaux** (exclus de Git par `.gitignore`) : `./data/keycloak`, `./data/mysql`, `./data/annonces`, et montage lecture seule de `./keycloak/smartcampus-realm.json`.

### Chaîne de dépendances (`depends_on`)

1. `eureka-server` → `config-server` (`service_healthy`).
2. Bases (`postgres`, `postgres-notifications`, `mysql`, `mongodb`), `rabbitmq`, `keycloak`.
3. Les 5 microservices attendent `eureka-server` (`healthy`), `config-server` (`healthy`), `rabbitmq` (`healthy`), `keycloak` (`started`) et leur base dédiée (`healthy`).
4. `api-gateway` attend `eureka-server` (`healthy`), `config-server` (`healthy`), `ms-notifications` (`healthy`), les 4 microservices Java (`started`) et `keycloak` (`started`).

### Dockerfiles applicatifs (8)

- `Backend/eureka-server/Dockerfile`
- `Backend/configserver/Dockerfile`
- `Backend/api-gateway/Dockerfile`
- `Backend/microservices/ms-reservations/Dockerfile`
- `Backend/microservices/ms-evenements/Dockerfile`
- `Backend/microservices/ms-annonces/Dockerfile`
- `Backend/microservices/ms-objets-perdus/Dockerfile`
- `Backend/microservices/ms-notifications/Dockerfile`

Aucun mot de passe n'est inscrit dans ces Dockerfiles.

## 2. Particularités Keycloak & Config Server Git

- **Keycloak** : l'export `Backend/keycloak/smartcampus-realm.json` définit uniquement le realm `SmartCampusRealm`, les rôles (`STUDENT`, `STAFF`, `ADMIN`) et les clients OIDC (`smart-campus-frontend`, `smart-campus-test`). Un nouveau clone ne dispose pas des utilisateurs locaux (`Backend/data/keycloak` non versionné) ; créez vos comptes manuellement dans `http://localhost:8180`.
- **Issuer vs JWKS** : les microservices valident `issuer=http://localhost:8180/realms/SmartCampusRealm` (claim émis pour le navigateur) tout en téléchargeant les clés publiques via le DNS interne `http://keycloak:8080/realms/SmartCampusRealm/protocol/openid-connect/certs`.
- **Config Server Git** : le dépôt externe <https://github.com/BechirHaboubi/smart-campus-config-repo.git> est indépendant et sert les profils `default` et `docker` (`ccc77ba`).
- **Surcharge `api-gateway`** : `command` dans `docker-compose.yml` passe `--spring.config.name=docker-override --spring.application.name=api-gateway --spring.config.import=configserver:http://config-server:8888` pour éviter le chargement additif de `http://localhost:8888` contenu dans `application.properties`.

## 3. Commandes Docker de référence

```powershell
# Validation syntaxique (sans afficher de secrets)
docker compose -f Backend/docker-compose.yml --env-file Backend/.env config --quiet

# Construction des images locales
docker compose -f Backend/docker-compose.yml --env-file Backend/.env build

# Démarrage détaché
docker compose -f Backend/docker-compose.yml --env-file Backend/.env up -d

# Vérification des états & logs
docker compose -f Backend/docker-compose.yml --env-file Backend/.env ps
docker logs --tail 50 ms-notifications

# Arrêt sans perte de données (ne PAS utiliser -v)
docker compose -f Backend/docker-compose.yml --env-file Backend/.env stop
docker compose -f Backend/docker-compose.yml --env-file Backend/.env down
```

## 4. État Docker Hub (non publié)

Les **8 images applicatives** sont construites **localement uniquement** et ne sont **pas publiées sur Docker Hub** à ce stade (`docker/config.json` ne contient aucune session active pour Docker Hub).

Images locales concernées :
- `smartcampus/eureka-server:1.0` (`794 MB`)
- `smartcampus/configserver:1.0` (`767 MB`)
- `smartcampus/api-gateway:1.0` (`790 MB`)
- `smartcampus/ms-reservations:1.0` (`863 MB`)
- `smartcampus/ms-evenements:1.0` (`868 MB`)
- `smartcampus/ms-annonces:1.0` (`868 MB`)
- `smartcampus/ms-objets-perdus:1.0` (`817 MB`)
- `smartcampus/ms-notifications:1.0` (`271 MB`)

### Procédure préparée (à exécuter manuellement si une publication est souhaitée)

Remplacer `<namespace>` par votre identifiant Docker Hub :

```powershell
docker login

docker tag smartcampus/eureka-server:1.0     <namespace>/smartcampus-eureka-server:1.0
docker tag smartcampus/configserver:1.0      <namespace>/smartcampus-configserver:1.0
docker tag smartcampus/api-gateway:1.0       <namespace>/smartcampus-api-gateway:1.0
docker tag smartcampus/ms-reservations:1.0   <namespace>/smartcampus-ms-reservations:1.0
docker tag smartcampus/ms-evenements:1.0     <namespace>/smartcampus-ms-evenements:1.0
docker tag smartcampus/ms-annonces:1.0       <namespace>/smartcampus-ms-annonces:1.0
docker tag smartcampus/ms-objets-perdus:1.0  <namespace>/smartcampus-ms-objets-perdus:1.0
docker tag smartcampus/ms-notifications:1.0  <namespace>/smartcampus-ms-notifications:1.0

docker push <namespace>/smartcampus-eureka-server:1.0
docker push <namespace>/smartcampus-configserver:1.0
docker push <namespace>/smartcampus-api-gateway:1.0
docker push <namespace>/smartcampus-ms-reservations:1.0
docker push <namespace>/smartcampus-ms-evenements:1.0
docker push <namespace>/smartcampus-ms-annonces:1.0
docker push <namespace>/smartcampus-ms-objets-perdus:1.0
docker push <namespace>/smartcampus-ms-notifications:1.0
```

Pour réutiliser ces images sur une autre machine sans rebuild, remplacer les champs `image:` dans `Backend/docker-compose.yml` par `<namespace>/smartcampus-<service>:1.0` (et retirer éventuellement `build:` sur un fichier Compose de déploiement dédié).
