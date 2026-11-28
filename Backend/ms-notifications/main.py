from contextlib import asynccontextmanager

from fastapi import FastAPI
from py_eureka_client.eureka_client import EurekaClient


APP_NAME = "MS-NOTIFICATIONS"
APP_VERSION = "1.0.0"
APP_PORT = 8085
APP_HOST = "localhost"

eureka_client = EurekaClient(
    eureka_server="http://localhost:8761/eureka/",
    app_name=APP_NAME,
    instance_id=f"{APP_NAME.lower()}:{APP_PORT}",
    instance_host=APP_HOST,
    instance_port=APP_PORT,
    home_page_url=f"http://{APP_HOST}:{APP_PORT}/",
    status_page_url=f"http://{APP_HOST}:{APP_PORT}/info",
    health_check_url=f"http://{APP_HOST}:{APP_PORT}/health",
    renewal_interval_in_secs=30,
    duration_in_secs=90,
)


@asynccontextmanager
async def lifespan(app: FastAPI):
    await eureka_client.start()

    try:
        yield
    finally:
        await eureka_client.stop()


app = FastAPI(
    title="Smart Campus Notifications Service",
    description="Notifications microservice for Smart Campus",
    version=APP_VERSION,
    lifespan=lifespan,
)


@app.get("/")
async def root():
    return {
        "service": "ms-notifications",
        "status": "UP"
    }


@app.get("/health")
async def health():
    return {
        "status": "UP"
    }


@app.get("/info")
async def info():
    return {
        "app": {
            "name": "ms-notifications",
            "version": APP_VERSION,
            "description": "Notifications microservice for Smart Campus",
            "team": "4DAS11-Groupe2",
            "technology": "FastAPI"
        }
    }
@app.get("/api/notifications/ping")
async def notifications_ping():
    return {
        "service": "ms-notifications",
        "status": "UP",
        "message": "Request routed successfully"
    }