import json
import logging
import os
import threading
import time
from typing import Tuple

import pika

from database import save_event_notification

logger = logging.getLogger("ms-notifications.consumer")

EVENTS_EXCHANGE = "smartcampus.events"
DLX_EXCHANGE = "smartcampus.events.dlx"
DLQ_NAME = "smartcampus.events.dlq"
NOTIFICATIONS_QUEUE = "notifications.events.queue"

ROUTING_KEYS = [
    "reservation.approved",
    "reservation.rejected",
    "event.published",
    "item.match-proposed",
    "claim.approved",
    "claim.rejected",
    "item.returned",
    "content.created",
]


def _build_title_and_message(event_type: str, entity_id: str, payload: dict) -> Tuple[str, str]:
    if event_type == "ReservationApproved":
        res_name = payload.get("resourceName") or payload.get("resourceId") or ""
        return "Réservation approuvée", f"Votre réservation #{entity_id} ({res_name}) a été approuvée."
    if event_type == "ReservationRejected":
        res_name = payload.get("resourceName") or payload.get("resourceId") or ""
        return "Réservation refusée", f"Votre réservation #{entity_id} ({res_name}) a été refusée."
    if event_type == "EventPublished":
        title = payload.get("title") or f"#{entity_id}"
        return "Nouvel événement publié", f"L'événement « {title} » est désormais publié."
    if event_type == "ItemMatchProposed":
        title = payload.get("itemTitle") or f"#{entity_id}"
        score = payload.get("score")
        return "Correspondance détectée", f"Correspondance possible pour l'objet « {title} » (score={score})."
    if event_type == "ClaimApproved":
        title = payload.get("itemTitle") or payload.get("itemId") or ""
        return "Réclamation approuvée", f"Votre réclamation #{entity_id} ({title}) a été approuvée."
    if event_type == "ClaimRejected":
        title = payload.get("itemTitle") or payload.get("itemId") or ""
        return "Réclamation refusée", f"Votre réclamation #{entity_id} ({title}) a été refusée."
    if event_type == "ItemReturned":
        title = payload.get("itemTitle") or f"#{entity_id}"
        return "Objet restitué", f"L'objet « {title} » a été restitué."
    if event_type == "ContentCreated":
        title = payload.get("title") or f"#{entity_id}"
        return "Nouvelle annonce", f"Une nouvelle annonce « {title} » a été publiée."
    return f"Événement {event_type}", f"Événement {event_type} reçu pour l'entité {entity_id}."


class NotificationConsumer:
    def __init__(self):
        self._stop_event = threading.Event()
        self._thread = None
        self.connected = False

    def start(self):
        if self._thread and self._thread.is_alive():
            return
        self._stop_event.clear()
        self._thread = threading.Thread(target=self._run_loop, name="rabbitmq-consumer", daemon=True)
        self._thread.start()

    def stop(self):
        self._stop_event.set()
        if self._thread:
            self._thread.join(timeout=3)

    def _connection_params(self) -> pika.ConnectionParameters:
        host = os.getenv("RABBITMQ_HOST", "localhost")
        port = int(os.getenv("RABBITMQ_PORT", "5672"))
        user = os.getenv("RABBITMQ_USER", "guest")
        password = os.getenv("RABBITMQ_PASSWORD", "guest")
        credentials = pika.PlainCredentials(user, password)
        return pika.ConnectionParameters(host=host, port=port, credentials=credentials, heartbeat=60)

    def _run_loop(self):
        attempts = 0
        while not self._stop_event.is_set():
            connection = None
            try:
                connection = pika.BlockingConnection(self._connection_params())
                channel = connection.channel()
                channel.exchange_declare(exchange=EVENTS_EXCHANGE, exchange_type="topic", durable=True)
                channel.exchange_declare(exchange=DLX_EXCHANGE, exchange_type="direct", durable=True)
                channel.queue_declare(queue=DLQ_NAME, durable=True)
                channel.queue_bind(exchange=DLX_EXCHANGE, queue=DLQ_NAME, routing_key=DLQ_NAME)

                channel.queue_declare(
                    queue=NOTIFICATIONS_QUEUE,
                    durable=True,
                    arguments={
                        "x-dead-letter-exchange": DLX_EXCHANGE,
                        "x-dead-letter-routing-key": DLQ_NAME,
                    },
                )
                for rk in ROUTING_KEYS:
                    channel.queue_bind(exchange=EVENTS_EXCHANGE, queue=NOTIFICATIONS_QUEUE, routing_key=rk)

                channel.basic_qos(prefetch_count=10)
                channel.basic_consume(
                    queue=NOTIFICATIONS_QUEUE,
                    on_message_callback=self._on_message,
                    auto_ack=False,
                )
                self.connected = True
                attempts = 0
                logger.info("RabbitMQ consumer listening on %s", NOTIFICATIONS_QUEUE)

                while not self._stop_event.is_set():
                    connection.process_data_events(time_limit=1)
            except Exception as exc:
                self.connected = False
                attempts += 1
                delay = min(15, 2 * attempts)
                logger.warning("RabbitMQ consumer disconnected (%s). Retrying in %ss...", exc, delay)
                if self._stop_event.wait(delay):
                    break
            finally:
                self.connected = False
                if connection and connection.is_open:
                    try:
                        connection.close()
                    except Exception:
                        pass

    def _on_message(self, channel, method, properties, body: bytes):
        try:
            data = json.loads(body.decode("utf-8"))
            message_id = data.get("messageId") or getattr(properties, "message_id", None)
            event_type = str(data.get("eventType") or "")
            entity_id = str(data.get("entityId")) if data.get("entityId") is not None else None
            recipient_id = data.get("recipientId")
            payload = data.get("payload") if isinstance(data.get("payload"), dict) else {}

            if not event_type:
                raise ValueError("Missing eventType in message envelope")

            title, message = _build_title_and_message(event_type, entity_id or "", payload)
            inserted = save_event_notification(
                message_id=message_id,
                event_type=event_type,
                entity_id=entity_id,
                recipient_id=recipient_id,
                title=title,
                message=message,
                payload=payload,
            )
            if inserted:
                logger.info("Stored notification for event=%s messageId=%s", event_type, message_id)
            else:
                logger.info("Duplicate message ignored messageId=%s", message_id)
            channel.basic_ack(delivery_tag=method.delivery_tag)
        except Exception as exc:
            logger.error("Failed processing RabbitMQ message (sending to DLQ): %s", exc)
            channel.basic_nack(delivery_tag=method.delivery_tag, requeue=False)
