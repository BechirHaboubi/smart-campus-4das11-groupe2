import json
import logging
import os
from typing import Any, Dict, List, Optional

import psycopg
from psycopg.rows import dict_row

logger = logging.getLogger("ms-notifications.db")


def get_dsn() -> str:
    dsn = os.getenv("NOTIFICATIONS_DB_URL")
    if dsn:
        return dsn
    host = os.getenv("NOTIFICATIONS_DB_HOST", "localhost")
    port = os.getenv("NOTIFICATIONS_DB_PORT", "5432")
    dbname = os.getenv("NOTIFICATIONS_DB_NAME", "notifications_db")
    user = os.getenv("NOTIFICATIONS_DB_USER", "postgres")
    password = os.getenv("NOTIFICATIONS_DB_PASSWORD", "")
    if password:
        return f"postgresql://{user}:{password}@{host}:{port}/{dbname}"
    return f"postgresql://{user}@{host}:{port}/{dbname}"


def get_connection():
    return psycopg.connect(get_dsn(), autocommit=False)


def init_db() -> bool:
    ddl = """
    CREATE TABLE IF NOT EXISTS processed_messages (
        message_id VARCHAR(100) PRIMARY KEY,
        event_type VARCHAR(60) NOT NULL,
        processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
    );

    CREATE TABLE IF NOT EXISTS notifications (
        id BIGSERIAL PRIMARY KEY,
        message_id VARCHAR(100) UNIQUE,
        event_type VARCHAR(60) NOT NULL,
        entity_id VARCHAR(100),
        recipient_id VARCHAR(100),
        title VARCHAR(200) NOT NULL,
        message TEXT NOT NULL,
        payload_json TEXT,
        is_read BOOLEAN NOT NULL DEFAULT FALSE,
        created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
    );
    CREATE INDEX IF NOT EXISTS idx_notifications_recipient ON notifications (recipient_id);
    """
    try:
        with get_connection() as conn:
            with conn.cursor() as cur:
                cur.execute(ddl)
            conn.commit()
        logger.info("PostgreSQL notifications_db initialized successfully")
        return True
    except Exception as exc:
        logger.warning("Could not initialize PostgreSQL notifications_db: %s", exc)
        return False


def save_event_notification(
    message_id: Optional[str],
    event_type: str,
    entity_id: Optional[str],
    recipient_id: Optional[str],
    title: str,
    message: str,
    payload: Optional[Dict[str, Any]],
) -> bool:
    """
    Persist notification and record message_id atomically.
    Returns True if newly inserted, False if duplicate message_id.
    """
    with get_connection() as conn:
        with conn.cursor() as cur:
            if message_id:
                cur.execute(
                    "SELECT 1 FROM processed_messages WHERE message_id = %s",
                    (message_id,),
                )
                if cur.fetchone():
                    conn.rollback()
                    return False
                cur.execute(
                    "INSERT INTO processed_messages (message_id, event_type) VALUES (%s, %s)",
                    (message_id, event_type),
                )

            cur.execute(
                """
                INSERT INTO notifications
                    (message_id, event_type, entity_id, recipient_id, title, message, payload_json)
                VALUES (%s, %s, %s, %s, %s, %s, %s)
                """,
                (
                    message_id,
                    event_type,
                    entity_id,
                    recipient_id,
                    title,
                    message,
                    json.dumps(payload, ensure_ascii=False) if payload is not None else None,
                ),
            )
        conn.commit()
    return True


def list_notifications(user_id: Optional[str], include_all: bool = False) -> List[Dict[str, Any]]:
    with get_connection() as conn:
        with conn.cursor(row_factory=dict_row) as cur:
            if include_all:
                cur.execute(
                    "SELECT id, message_id, event_type, entity_id, recipient_id, title, message, "
                    "is_read, created_at FROM notifications ORDER BY created_at DESC LIMIT 200"
                )
            else:
                cur.execute(
                    "SELECT id, message_id, event_type, entity_id, recipient_id, title, message, "
                    "is_read, created_at FROM notifications "
                    "WHERE recipient_id = %s OR recipient_id IS NULL "
                    "ORDER BY created_at DESC LIMIT 200",
                    (user_id,),
                )
            rows = cur.fetchall()
            for r in rows:
                if r.get("created_at") is not None:
                    r["created_at"] = r["created_at"].isoformat()
            return rows


def get_notification(notif_id: int) -> Optional[Dict[str, Any]]:
    with get_connection() as conn:
        with conn.cursor(row_factory=dict_row) as cur:
            cur.execute(
                "SELECT id, message_id, event_type, entity_id, recipient_id, title, message, "
                "payload_json, is_read, created_at FROM notifications WHERE id = %s",
                (notif_id,),
            )
            row = cur.fetchone()
            if row and row.get("created_at") is not None:
                row["created_at"] = row["created_at"].isoformat()
            return row


def mark_as_read(notif_id: int) -> Optional[Dict[str, Any]]:
    with get_connection() as conn:
        with conn.cursor(row_factory=dict_row) as cur:
            cur.execute(
                "UPDATE notifications SET is_read = TRUE WHERE id = %s "
                "RETURNING id, message_id, event_type, entity_id, recipient_id, title, message, "
                "is_read, created_at",
                (notif_id,),
            )
            row = cur.fetchone()
            conn.commit()
            if row and row.get("created_at") is not None:
                row["created_at"] = row["created_at"].isoformat()
            return row


def ping_db() -> bool:
    try:
        with get_connection() as conn:
            with conn.cursor() as cur:
                cur.execute("SELECT 1")
        return True
    except Exception:
        return False
