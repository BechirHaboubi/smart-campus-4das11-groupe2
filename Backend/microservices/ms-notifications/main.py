import os
from typing import List, Optional
import requests
import jwt
from contextlib import asynccontextmanager
from fastapi import Depends, FastAPI, HTTPException, Query, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from pydantic import BaseModel
from py_eureka_client.eureka_client import EurekaClient

from consumer import NotificationConsumer
from database import get_notification, init_db, list_notifications, mark_as_read, ping_db

# ---------------------------------------------------------------------------
# 1. Load config from Config Server FIRST
# ---------------------------------------------------------------------------

def load_config():
    try:
        config_server_url = os.getenv(
            "CONFIG_SERVER_URL",
            "http://localhost:8888/ms-notifications/default",
        )
        response = requests.get(config_server_url)
        response.raise_for_status()
        data = response.json()
        config = {}
        for source in reversed(data.get("propertySources", [])):
            config.update(source.get("source", {}))
        return config
    except Exception as e:
        print(f"Could not load config from server: {e}. Using defaults.")
        return {}

config = load_config()

# ---------------------------------------------------------------------------
# 2. Configuration (uses config server values with env var fallback)
# ---------------------------------------------------------------------------

APP_NAME = "MS-NOTIFICATIONS"
APP_VERSION = "1.0.0"
APP_DESCRIPTION = "Notifications microservice for Smart Campus"
APP_TEAM = "4DAS11-Groupe2"

SERVER_PORT = int(config.get("app.port", os.getenv("SERVER_PORT", "8085")))
APP_HOST = config.get("app.host", os.getenv("APP_HOST", "localhost"))
EUREKA_SERVER = config.get("eureka.server", os.getenv("EUREKA_SERVER", "http://localhost:8761/eureka/"))
INSTANCE_ID = f"ms-notifications:{SERVER_PORT}"

KEYCLOAK_ISSUER = os.getenv(
    "KEYCLOAK_ISSUER",
    config.get("keycloak.issuer-uri", "http://localhost:8180/realms/SmartCampusRealm"),
)
KEYCLOAK_JWKS_URI = os.getenv(
    "KEYCLOAK_JWKS_URI",
    config.get(
        "keycloak.jwk-set-uri",
        "http://localhost:8180/realms/SmartCampusRealm/protocol/openid-connect/certs",
    ),
)

_bearer_scheme = HTTPBearer(auto_error=False)
_jwk_client = jwt.PyJWKClient(KEYCLOAK_JWKS_URI)


def verify_jwt(credentials: HTTPAuthorizationCredentials = Depends(_bearer_scheme)):
    if credentials is None or credentials.scheme.lower() != "bearer":
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Missing or invalid Authorization header",
        )
    try:
        signing_key = _jwk_client.get_signing_key_from_jwt(credentials.credentials)
        return jwt.decode(
            credentials.credentials,
            signing_key.key,
            algorithms=["RS256"],
            issuer=KEYCLOAK_ISSUER,
            options={"verify_aud": False},
        )
    except jwt.PyJWTError as exc:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail=f"Invalid JWT token: {exc}",
        )

# ---------------------------------------------------------------------------
# 3. Eureka client (now uses values from config server)
# ---------------------------------------------------------------------------

eureka_client = EurekaClient(
    eureka_server=EUREKA_SERVER,
    app_name=APP_NAME,
    instance_id=INSTANCE_ID,
    instance_host=APP_HOST,
    instance_port=SERVER_PORT,
    home_page_url=f"http://{APP_HOST}:{SERVER_PORT}/",
    status_page_url=f"http://{APP_HOST}:{SERVER_PORT}/info",
    health_check_url=f"http://{APP_HOST}:{SERVER_PORT}/health",
    renewal_interval_in_secs=30,
    duration_in_secs=90,
)



import logging

# Ensure application INFO logs (e.g. RabbitMQ consumer) appear under Uvicorn.
logging.basicConfig(level=logging.INFO, format="%(levelname)s: %(name)s: %(message)s")

notification_consumer = NotificationConsumer()


def _extract_roles(claims: dict) -> list:
    realm_access = claims.get("realm_access") or {}
    roles = realm_access.get("roles")
    return roles if isinstance(roles, list) else []


# ---------------------------------------------------------------------------
# Cycle de vie FastAPI
# ---------------------------------------------------------------------------

@asynccontextmanager
async def lifespan(app: FastAPI):
    init_db()
    notification_consumer.start()
    # Enregistrement de cette instance dans Eureka.
    await eureka_client.start()

    try:
        yield
    finally:
        notification_consumer.stop()
        # Désenregistrement propre lorsque Uvicorn est arrêté avec Ctrl+C.
        await eureka_client.stop()


# ---------------------------------------------------------------------------
# Application FastAPI
# ---------------------------------------------------------------------------

app = FastAPI(
    title="Smart Campus Notifications Service",
    description=APP_DESCRIPTION,
    version=APP_VERSION,
    lifespan=lifespan,
    servers=[{"url": "/", "description": "Via API Gateway"}],
)


# ---------------------------------------------------------------------------
# Endpoints techniques
# ---------------------------------------------------------------------------

@app.get("/")
async def root():
    return {
        "service": "ms-notifications",
        "status": "UP",
        "instancePort": str(SERVER_PORT),
    }


@app.get("/health")
async def health():
    return {
        "status": "UP",
        "service": "ms-notifications",
        "instancePort": str(SERVER_PORT),
        "database": "UP" if ping_db() else "DOWN",
        "rabbitmqConsumer": "UP" if notification_consumer.connected else "DOWN",
    }


@app.get("/info")
async def info():
    return {
        "app": {
            "name": "ms-notifications",
            "version": APP_VERSION,
            "description": APP_DESCRIPTION,
            "team": APP_TEAM,
            "technology": "FastAPI",
            "instanceId": INSTANCE_ID,
            "instancePort": str(SERVER_PORT),
        }
    }


@app.get(
    "/api/notifications/ping",
    responses={
        401: {"description": "JWT manquant ou invalide"},
    },
)
async def notifications_ping(claims: dict = Depends(verify_jwt)):
    return {
        "service": "ms-notifications",
        "status": "UP",
        "instancePort": str(SERVER_PORT),
        "message": "Request routed successfully",
    }


class NotificationOut(BaseModel):
    id: int
    message_id: Optional[str] = None
    event_type: str
    entity_id: Optional[str] = None
    recipient_id: Optional[str] = None
    title: str
    message: str
    is_read: bool
    created_at: str


class NotificationDetailOut(NotificationOut):
    payload_json: Optional[str] = None


@app.get(
    "/api/notifications",
    response_model=List[NotificationOut],
    responses={
        401: {"description": "JWT manquant ou invalide"},
    },
)
async def get_notifications(
    all: bool = Query(default=False),
    claims: dict = Depends(verify_jwt),
):
    roles = _extract_roles(claims)
    include_all = all and ("ADMIN" in roles)
    return list_notifications(user_id=claims.get("sub"), include_all=include_all)


@app.get(
    "/api/notifications/{notif_id}",
    response_model=NotificationDetailOut,
    responses={
        401: {"description": "JWT manquant ou invalide"},
        403: {"description": "Accès refusé (notification d'un autre utilisateur)"},
        404: {"description": "Notification introuvable"},
    },
)
async def get_notification_by_id(
    notif_id: int,
    claims: dict = Depends(verify_jwt),
):
    notif = get_notification(notif_id)
    if not notif:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Notification not found")
    roles = _extract_roles(claims)
    recipient = notif.get("recipient_id")
    if recipient is not None and recipient != claims.get("sub") and "ADMIN" not in roles:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Forbidden")
    return notif


@app.patch(
    "/api/notifications/{notif_id}/read",
    response_model=NotificationOut,
    responses={
        401: {"description": "JWT manquant ou invalide"},
        403: {"description": "Accès refusé (notification d'un autre utilisateur)"},
        404: {"description": "Notification introuvable"},
    },
)
async def mark_notification_read(
    notif_id: int,
    claims: dict = Depends(verify_jwt),
):
    notif = get_notification(notif_id)
    if not notif:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Notification not found")
    roles = _extract_roles(claims)
    recipient = notif.get("recipient_id")
    if recipient is not None and recipient != claims.get("sub") and "ADMIN" not in roles:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Forbidden")
    return mark_as_read(notif_id)