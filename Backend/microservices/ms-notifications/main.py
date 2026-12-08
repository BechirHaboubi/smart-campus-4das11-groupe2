import os
from contextlib import asynccontextmanager

from fastapi import FastAPI
from py_eureka_client.eureka_client import EurekaClient


# ---------------------------------------------------------------------------
# Configuration
# ---------------------------------------------------------------------------

APP_NAME = "MS-NOTIFICATIONS"
APP_VERSION = "1.0.0"
APP_DESCRIPTION = "Notifications microservice for Smart Campus"
APP_TEAM = "4DAS11-Groupe2"

# Chaque processus lit son port depuis la variable d'environnement.
# Valeur par défaut : 8085.
SERVER_PORT = int(os.getenv("SERVER_PORT", "8085"))

# Identifiant unique dans Eureka :
# ms-notifications:8085 ou ms-notifications:8185.
INSTANCE_ID = os.getenv(
    "EUREKA_INSTANCE_INSTANCE_ID",
    f"ms-notifications:{SERVER_PORT}",
)

# Adresse utilisée pour les URLs publiées dans Eureka.
APP_HOST = os.getenv("APP_HOST", "localhost")

EUREKA_SERVER = os.getenv(
    "EUREKA_SERVER",
    "http://localhost:8761/eureka/",
)


# ---------------------------------------------------------------------------
# Client Eureka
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


# ---------------------------------------------------------------------------
# Cycle de vie FastAPI
# ---------------------------------------------------------------------------

@asynccontextmanager
async def lifespan(app: FastAPI):
    # Enregistrement de cette instance dans Eureka.
    await eureka_client.start()

    try:
        yield
    finally:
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


@app.get("/api/notifications/ping")
async def notifications_ping():
    return {
        "service": "ms-notifications",
        "status": "UP",
        "instancePort": str(SERVER_PORT),
        "message": "Request routed successfully",
    }