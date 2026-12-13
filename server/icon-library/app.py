import hashlib
import json
import math
import os
import re
import sqlite3
import uuid
from contextlib import contextmanager
from datetime import datetime, timedelta, timezone
from xml.etree import ElementTree

from fastapi import FastAPI, Header, HTTPException, Query, Request
from pydantic import BaseModel, Field


DB_PATH = os.environ.get("ICON_LIBRARY_DB", "/data/icons.sqlite3")
MAX_PAYLOAD_BYTES = 256 * 1024
MAX_LIST_RESPONSE_BYTES = 1024 * 1024
MAX_DATABASE_BYTES = 650 * 1024 * 1024
DATABASE_WRITE_RESERVE = 1024 * 1024
MAX_UPLOADS_PER_HOUR = 8
MAX_ICONS = 3000
MAX_LIKES = 100000
MAX_TRACKED_DEVICES = 10000
ANDROID_NS = "{http://schemas.android.com/apk/res/android}"
AAPT_ATTR = "{http://schemas.android.com/aapt}attr"
CONTROL_CHARS = re.compile(r"[\x00-\x1f\x7f]")
PATH_DATA = re.compile(r"^[MmZzLlHhVvCcSsQqTtAa0-9eE+.,\s-]+$")
ALLOWED_TYPES = {"ringer_silent", "ringer_vibrate", "ringer_alarm", "battery", "bluetooth", "signal", "wifi"}
BLUETOOTH_STATES = {"connected", "download", "upload"} | {f"battery_{i}" for i in range(10)}
VECTOR_ELEMENTS = {"vector", "group", "path", "clip-path"}
BLUETOOTH_ELEMENTS = VECTOR_ELEMENTS | {
    AAPT_ATTR, "gradient", "item", "animated-vector", "target", "set",
    "animator", "objectAnimator", "propertyValuesHolder", "keyframe",
    "pathInterpolator", "linearInterpolator", "accelerateInterpolator",
    "decelerateInterpolator", "accelerateDecelerateInterpolator", "cycleInterpolator",
    "anticipateInterpolator", "overshootInterpolator", "anticipateOvershootInterpolator",
    "bounceInterpolator",
}

app = FastAPI(title="Flyme Status Bar Sizer Icon Library", docs_url=None, redoc_url=None)


class Upload(BaseModel):
    type: str
    name: str = Field(min_length=1, max_length=48)
    payload: str = Field(min_length=1)


def now():
    return datetime.now(timezone.utc)


def ensure_storage_space(additional_bytes=0):
    current_bytes = sum(os.path.getsize(path) for path in
                        (DB_PATH, DB_PATH + "-wal", DB_PATH + "-shm") if os.path.exists(path))
    if current_bytes + additional_bytes + DATABASE_WRITE_RESERVE > MAX_DATABASE_BYTES:
        raise HTTPException(507, "Online icon library storage limit reached")


@contextmanager
def database():
    connection = sqlite3.connect(DB_PATH, timeout=10)
    connection.row_factory = sqlite3.Row
    connection.execute("PRAGMA foreign_keys=ON")
    try:
        yield connection
        connection.commit()
    except Exception:
        connection.rollback()
        raise
    finally:
        connection.close()


@app.on_event("startup")
def initialize():
    os.makedirs(os.path.dirname(DB_PATH), exist_ok=True)
    with database() as connection:
        connection.execute("PRAGMA journal_mode=WAL")
        connection.executescript("""
            CREATE TABLE IF NOT EXISTS icons (
                id TEXT PRIMARY KEY,
                type TEXT NOT NULL,
                name TEXT NOT NULL,
                payload TEXT NOT NULL,
                payload_sha256 TEXT NOT NULL,
                created_at TEXT NOT NULL,
                owner_device_id TEXT,
                download_count INTEGER NOT NULL DEFAULT 0,
                UNIQUE(type, payload_sha256)
            );
            CREATE TABLE IF NOT EXISTS likes (
                icon_id TEXT NOT NULL REFERENCES icons(id) ON DELETE CASCADE,
                device_id TEXT NOT NULL,
                created_at TEXT NOT NULL,
                PRIMARY KEY(icon_id, device_id)
            );
            CREATE TABLE IF NOT EXISTS upload_limits (
                device_id TEXT PRIMARY KEY,
                window_started TEXT NOT NULL,
                upload_count INTEGER NOT NULL
            );
        """)
        columns = {row[1] for row in connection.execute("PRAGMA table_info(icons)")}
        if "owner_device_id" not in columns:
            connection.execute("ALTER TABLE icons ADD COLUMN owner_device_id TEXT")
        if "download_count" not in columns:
            connection.execute("ALTER TABLE icons ADD COLUMN download_count INTEGER NOT NULL DEFAULT 0")


def require_device(device_id):
    if not device_id or len(device_id) > 64:
        raise HTTPException(400, "Missing device identity")
    try:
        return str(uuid.UUID(device_id))
    except ValueError as error:
        raise HTTPException(400, "Invalid device identity") from error


def validate_vector(payload, *, bluetooth=False, require_drawing=False):
    if "<!DOCTYPE" in payload.upper() or "<!ENTITY" in payload.upper():
        raise HTTPException(422, "External XML declarations are not allowed")
    try:
        root = ElementTree.fromstring(payload)
    except ElementTree.ParseError as error:
        raise HTTPException(422, "Invalid vector XML") from error
    if root.tag != "vector" and not (bluetooth and root.tag == "animated-vector"):
        raise HTTPException(422, "Vector XML root must be vector")
    elements = BLUETOOTH_ELEMENTS if bluetooth else VECTOR_ELEMENTS
    has_visible_path = False
    for node in root.iter():
        if node.tag not in elements:
            raise HTTPException(422, "Unsupported vector XML element")
        for key, value in node.attrib.items():
            if key.startswith(ANDROID_NS) and value.strip().startswith(("@", "?")):
                raise HTTPException(422, "External resource references are not allowed")
            if key.startswith("{") and not key.startswith(ANDROID_NS):
                raise HTTPException(422, "Unsupported vector XML namespace")
    if root.tag == "animated-vector":
        return
    try:
        viewport = (float(root.attrib[ANDROID_NS + "viewportWidth"]),
                    float(root.attrib[ANDROID_NS + "viewportHeight"]))
    except (KeyError, ValueError) as error:
        raise HTTPException(422, "Vector viewport is invalid") from error
    if not require_drawing:
        return viewport
    if not all(math.isfinite(value) and value > 0 for value in viewport):
        raise HTTPException(422, "Vector viewport must contain finite positive values")
    root_alpha = unit_value(root.attrib.get(ANDROID_NS + "alpha"), "alpha")
    for node in root.iter("path"):
        path_data = node.attrib.get(ANDROID_NS + "pathData", "").strip()
        if not path_data or not PATH_DATA.fullmatch(path_data) or path_data[0] not in "Mm":
            raise HTTPException(422, "Vector pathData is invalid")
        fill_alpha = color_alpha(node.attrib.get(ANDROID_NS + "fillColor"))
        stroke_alpha = color_alpha(node.attrib.get(ANDROID_NS + "strokeColor"))
        fill_opacity = unit_value(node.attrib.get(ANDROID_NS + "fillAlpha"), "fillAlpha")
        stroke_opacity = unit_value(node.attrib.get(ANDROID_NS + "strokeAlpha"), "strokeAlpha")
        try:
            stroke_width = float(node.attrib.get(ANDROID_NS + "strokeWidth", "0"))
        except ValueError as error:
            raise HTTPException(422, "Vector strokeWidth is invalid") from error
        if not math.isfinite(stroke_width) or stroke_width < 0:
            raise HTTPException(422, "Vector strokeWidth is invalid")
        if root_alpha > 0 and (
                (fill_alpha > 0 and fill_opacity > 0)
                or (stroke_alpha > 0 and stroke_opacity > 0 and stroke_width > 0)):
            has_visible_path = True
    if require_drawing and not has_visible_path:
        raise HTTPException(422, "Vector drawing bounds cannot be empty")
    return viewport


def color_alpha(value):
    if not value:
        return 0
    if not value.startswith("#") or len(value) not in (4, 5, 7, 9):
        raise HTTPException(422, "Vector color format is invalid")
    digits = value[1:]
    try:
        if len(digits) in (3, 4):
            alpha = digits[0] * 2 if len(digits) == 4 else "f"
        else:
            alpha = digits[:2] if len(digits) == 8 else "ff"
        return int(alpha, 16)
    except ValueError as error:
        raise HTTPException(422, "Vector color format is invalid") from error


def unit_value(value, name):
    if value is None:
        return 1.0
    try:
        result = float(value)
    except ValueError as error:
        raise HTTPException(422, f"Vector {name} is invalid") from error
    if not math.isfinite(result) or result < 0 or result > 1:
        raise HTTPException(422, f"Vector {name} is invalid")
    return result


def validate_payload(kind, payload):
    if kind not in ALLOWED_TYPES:
        raise HTTPException(422, "Unsupported icon type")
    if len(payload.encode("utf-8")) > MAX_PAYLOAD_BYTES:
        raise HTTPException(413, "Icon payload is too large")
    if kind.startswith("ringer_"):
        validate_vector(payload)
        return
    if kind == "bluetooth":
        validate_bluetooth_pack(payload)
        return
    if kind == "signal":
        validate_signal_pack(payload)
        return
    if kind == "wifi":
        validate_wifi_pack(payload)
        return
    try:
        pack = json.loads(payload)
    except json.JSONDecodeError as error:
        raise HTTPException(422, "Invalid battery icon JSON") from error
    if not isinstance(pack, dict) or pack.get("version") not in (1, 2):
        raise HTTPException(422, "Unsupported battery icon package")
    viewport = None
    for key in ("shellXml", "fillXml"):
        if not isinstance(pack.get(key), str) or not pack[key].strip():
            raise HTTPException(422, f"Missing {key}")
        current_viewport = validate_vector(pack[key])
        if viewport is not None and current_viewport != viewport:
            raise HTTPException(422, "Battery icon viewports must match")
        viewport = current_viewport
    for key in ("backgroundXml", "chargingXml", "quickChargingXml"):
        if pack.get(key):
            if not isinstance(pack[key], str) or validate_vector(pack[key]) != viewport:
                raise HTTPException(422, "Battery icon viewports must match")
    if not isinstance(pack.get("name"), str) or not pack["name"].strip():
        raise HTTPException(422, "Battery package name is required")


def validate_bluetooth_pack(payload):
    try:
        pack = json.loads(payload)
    except json.JSONDecodeError as error:
        raise HTTPException(422, "Invalid Bluetooth icon JSON") from error
    if not isinstance(pack, dict) or pack.get("version") != 1:
        raise HTTPException(422, "Unsupported Bluetooth icon package")
    icons = pack.get("icons")
    if not isinstance(icons, dict) or icons.keys() != BLUETOOTH_STATES:
        raise HTTPException(422, "Bluetooth icon package must contain all 13 states")
    for state, xml in icons.items():
        if not isinstance(xml, str) or not xml.strip():
            raise HTTPException(422, f"Missing Bluetooth vector: {state}")
        validate_vector(xml, bluetooth=True)


def validate_signal_vector_array(group, key, expected_len, viewport=None):
    values = group.get(key)
    if not isinstance(values, list) or len(values) != expected_len:
        raise HTTPException(422, f"Signal icon package requires {expected_len} vectors for {key}")
    for xml in values:
        if not isinstance(xml, str) or not xml.strip():
            raise HTTPException(422, f"Missing signal vector in {key}")
        current = validate_vector(xml)
        if viewport is not None and current != viewport:
            raise HTTPException(422, "Signal icon viewports in a group must match")
        viewport = current
    return viewport


def validate_signal_pack(payload):
    try:
        pack = json.loads(payload)
    except json.JSONDecodeError as error:
        raise HTTPException(422, "Invalid signal icon JSON") from error
    if not isinstance(pack, dict) or pack.get("version") != 1:
        raise HTTPException(422, "Unsupported signal icon package")
    if not isinstance(pack.get("name"), str) or not pack["name"].strip():
        raise HTTPException(422, "Signal package name is required")
    mode = pack.get("mode", "bars")
    if mode not in ("bars", "levels"):
        raise HTTPException(422, "Unsupported signal icon mode")
    inactive_alpha = pack.get("inactiveAlpha", 0.3)
    if not isinstance(inactive_alpha, (int, float)) or isinstance(inactive_alpha, bool) or not (0 <= inactive_alpha <= 1):
        raise HTTPException(422, "Signal inactiveAlpha must be between 0 and 1")
    single = pack.get("single")
    dual = pack.get("dual")
    if not isinstance(single, dict) or not isinstance(dual, dict):
        raise HTTPException(422, "Signal icon package must contain single and dual groups")
    if mode == "bars":
        s_vp = validate_signal_vector_array(single, "bars", 4)
        for opt_key in ("backgroundXml", "emptyXml"):
            if single.get(opt_key):
                if not isinstance(single[opt_key], str) or validate_vector(single[opt_key]) != s_vp:
                    raise HTTPException(422, "Signal icon viewports in single group must match")
        d_vp = validate_signal_vector_array(dual, "primaryBars", 4)
        validate_signal_vector_array(dual, "secondaryBars", 4, d_vp)
        for opt_key in ("backgroundXml", "emptyXml"):
            if dual.get(opt_key):
                if not isinstance(dual[opt_key], str) or validate_vector(dual[opt_key]) != d_vp:
                    raise HTTPException(422, "Signal icon viewports in dual group must match")
    else:
        validate_signal_vector_array(single, "levels", 5)
        d_vp = validate_signal_vector_array(dual, "primaryLevels", 5)
        validate_signal_vector_array(dual, "secondaryLevels", 5, d_vp)


def validate_wifi_vector_array(group, key, expected_len, viewport=None):
    values = group.get(key)
    if not isinstance(values, list) or len(values) != expected_len:
        raise HTTPException(422, f"Wi-Fi icon package requires {expected_len} vectors for {key}")
    for xml in values:
        if not isinstance(xml, str) or not xml.strip():
            raise HTTPException(422, f"Missing Wi-Fi vector in {key}")
        current = validate_vector(xml, require_drawing=True)
        if viewport is not None and current != viewport:
            raise HTTPException(422, "Wi-Fi icon viewports in a group must match")
        viewport = current
    return viewport


def validate_wifi_pack(payload):
    try:
        pack = json.loads(payload)
    except json.JSONDecodeError as error:
        raise HTTPException(422, "Invalid Wi-Fi icon JSON") from error
    if not isinstance(pack, dict) or pack.get("version") != 1:
        raise HTTPException(422, "Unsupported Wi-Fi icon package")
    if not isinstance(pack.get("name"), str) or not pack["name"].strip():
        raise HTTPException(422, "Wi-Fi package name is required")
    mode = pack.get("mode", "bands")
    if mode not in ("bands", "levels"):
        raise HTTPException(422, "Unsupported Wi-Fi icon mode")
    inactive_alpha = pack.get("inactiveAlpha", 0.3)
    if not isinstance(inactive_alpha, (int, float)) or isinstance(inactive_alpha, bool) or not (0 <= inactive_alpha <= 1):
        raise HTTPException(422, "Wi-Fi inactiveAlpha must be between 0 and 1")
    single = pack.get("single")
    dual = pack.get("dual")
    if not isinstance(single, dict) or not isinstance(dual, dict):
        raise HTTPException(422, "Wi-Fi icon package must contain single and dual groups")
    if mode == "bands":
        s_vp = validate_wifi_vector_array(single, "bands", 3)
        for opt_key in ("backgroundXml", "emptyXml"):
            if single.get(opt_key):
                if not isinstance(single[opt_key], str) or validate_vector(
                        single[opt_key], require_drawing=True) != s_vp:
                    raise HTTPException(422, "Wi-Fi icon viewports in single group must match")
        d_vp = validate_wifi_vector_array(dual, "primaryBands", 3)
        validate_wifi_vector_array(dual, "secondaryBands", 3, d_vp)
        for opt_key in ("backgroundXml", "emptyXml"):
            if dual.get(opt_key):
                if not isinstance(dual[opt_key], str) or validate_vector(
                        dual[opt_key], require_drawing=True) != d_vp:
                    raise HTTPException(422, "Wi-Fi icon viewports in dual group must match")
    else:
        validate_wifi_vector_array(single, "levels", 5)
        d_vp = validate_wifi_vector_array(dual, "primaryLevels", 5)
        validate_wifi_vector_array(dual, "secondaryLevels", 5, d_vp)


def icon_result(connection, row, device_id):
    likes = connection.execute("SELECT COUNT(*) FROM likes WHERE icon_id = ?", (row["id"],)).fetchone()[0]
    liked = connection.execute("SELECT 1 FROM likes WHERE icon_id = ? AND device_id = ?",
                               (row["id"], device_id)).fetchone() is not None
    return {"id": row["id"], "type": row["type"], "name": row["name"],
            "payload": row["payload"], "likes": likes, "liked": liked,
            "createdAt": row["created_at"], "owned": row["owner_device_id"] == device_id,
            "downloadCount": row["download_count"]}


@app.get("/healthz")
def health():
    with database() as connection:
        connection.execute("SELECT 1")
    return {"ok": True}


@app.get("/v1/icons")
def list_icons(type: str = Query(...), sort: str = Query("popular"),
               limit: int = Query(40, ge=1, le=60), x_device_id: str = Header(None)):
    if type not in ALLOWED_TYPES or sort not in {"popular", "latest"}:
        raise HTTPException(422, "Invalid icon query")
    device_id = require_device(x_device_id)
    ordering = "like_count DESC, i.created_at DESC" if sort == "popular" else "i.created_at DESC"
    with database() as connection:
        rows = connection.execute(f"""
            SELECT i.*, COUNT(l.device_id) AS like_count FROM icons i
            LEFT JOIN likes l ON l.icon_id = i.id
            WHERE i.type = ?
            GROUP BY i.id
            ORDER BY {ordering}
            LIMIT ?
        """, (type, limit)).fetchall()
        if type not in ("bluetooth", "signal", "wifi"):
            return {"items": [icon_result(connection, row, device_id) for row in rows]}
        items = []
        remaining = MAX_LIST_RESPONSE_BYTES - len(b'{"items":[]}')
        for row in rows:
            item = icon_result(connection, row, device_id)
            remaining -= len(json.dumps(item, ensure_ascii=False, separators=(",", ":")).encode("utf-8")) + 1
            if remaining < 0:
                break
            items.append(item)
        return {"items": items}


@app.get("/v1/icons/{icon_id}")
def get_icon(icon_id: str, x_device_id: str = Header(None)):
    device_id = require_device(x_device_id)
    with database() as connection:
        row = connection.execute("SELECT * FROM icons WHERE id = ?", (icon_id,)).fetchone()
        if row is None:
            raise HTTPException(404, "Icon not found")
        return {"item": icon_result(connection, row, device_id)}


@app.post("/v1/icons")
def upload_icon(body: Upload, x_device_id: str = Header(None)):
    device_id = require_device(x_device_id)
    name = body.name.strip()
    if not name or CONTROL_CHARS.search(name):
        raise HTTPException(422, "Invalid icon name")
    validate_payload(body.type, body.payload)
    timestamp = now()
    digest = hashlib.sha256(body.payload.encode("utf-8")).hexdigest()
    with database() as connection:
        connection.execute("BEGIN IMMEDIATE")
        current = connection.execute("SELECT * FROM upload_limits WHERE device_id = ?",
                                     (device_id,)).fetchone()
        if current is None or timestamp - datetime.fromisoformat(current["window_started"]) >= timedelta(hours=1):
            if current is None:
                device_count = connection.execute("SELECT COUNT(*) FROM upload_limits").fetchone()[0]
                if device_count >= MAX_TRACKED_DEVICES:
                    raise HTTPException(429, "Online icon library device limit reached")
                ensure_storage_space()
            connection.execute("INSERT OR REPLACE INTO upload_limits VALUES (?, ?, 1)",
                               (device_id, timestamp.isoformat()))
        elif current["upload_count"] >= MAX_UPLOADS_PER_HOUR:
            raise HTTPException(429, "Upload limit reached; try again later")
        else:
            connection.execute("UPDATE upload_limits SET upload_count = upload_count + 1 WHERE device_id = ?",
                               (device_id,))
        row = connection.execute("SELECT * FROM icons WHERE type = ? AND payload_sha256 = ?",
                                 (body.type, digest)).fetchone()
        if row is None:
            icon_count = connection.execute("SELECT COUNT(*) FROM icons").fetchone()[0]
            if icon_count >= MAX_ICONS:
                raise HTTPException(507, "Online icon library icon limit reached")
            ensure_storage_space(len(body.payload.encode("utf-8")))
            icon_id = str(uuid.uuid4())
            connection.execute("""INSERT INTO icons
                (id, type, name, payload, payload_sha256, created_at, owner_device_id)
                VALUES (?, ?, ?, ?, ?, ?, ?)""",
                               (icon_id, body.type, name, body.payload, digest,
                                timestamp.isoformat(), device_id))
            row = connection.execute("SELECT * FROM icons WHERE id = ?", (icon_id,)).fetchone()
        return {"item": icon_result(connection, row, device_id)}


@app.delete("/v1/icons/{icon_id}")
def delete_icon(icon_id: str, x_device_id: str = Header(None)):
    device_id = require_device(x_device_id)
    with database() as connection:
        connection.execute("BEGIN IMMEDIATE")
        row = connection.execute("SELECT owner_device_id FROM icons WHERE id = ?", (icon_id,)).fetchone()
        if row is None:
            raise HTTPException(404, "Icon not found")
        if row["owner_device_id"] != device_id:
            raise HTTPException(403, "Only the uploader can delete this icon")
        connection.execute("DELETE FROM icons WHERE id = ?", (icon_id,))
        return {"deleted": True}


@app.post("/v1/icons/{icon_id}/download")
def record_download(icon_id: str, x_device_id: str = Header(None)):
    require_device(x_device_id)
    with database() as connection:
        connection.execute("BEGIN IMMEDIATE")
        connection.execute("UPDATE icons SET download_count = download_count + 1 WHERE id = ?", (icon_id,))
        row = connection.execute("SELECT * FROM icons WHERE id = ?", (icon_id,)).fetchone()
        if row is None:
            raise HTTPException(404, "Icon not found")
        return {"downloadCount": row["download_count"]}


@app.api_route("/v1/icons/{icon_id}/like", methods=["PUT", "DELETE"])
def set_like(icon_id: str, request: Request, x_device_id: str = Header(None)):
    device_id = require_device(x_device_id)
    with database() as connection:
        connection.execute("BEGIN IMMEDIATE")
        row = connection.execute("SELECT * FROM icons WHERE id = ?", (icon_id,)).fetchone()
        if row is None:
            raise HTTPException(404, "Icon not found")
        if request.method == "DELETE":
            connection.execute("DELETE FROM likes WHERE icon_id = ? AND device_id = ?", (icon_id, device_id))
        else:
            existing = connection.execute("SELECT 1 FROM likes WHERE icon_id = ? AND device_id = ?",
                                          (icon_id, device_id)).fetchone()
            if existing is None:
                like_count = connection.execute("SELECT COUNT(*) FROM likes").fetchone()[0]
                if like_count >= MAX_LIKES:
                    raise HTTPException(507, "Online icon library like limit reached")
                ensure_storage_space()
                connection.execute("INSERT INTO likes VALUES (?, ?, ?)",
                                   (icon_id, device_id, now().isoformat()))
        return {"item": icon_result(connection, row, device_id), "type": row["type"]}
