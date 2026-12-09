import gzip
import json
import os
import shutil
import sqlite3
import sys
from contextlib import closing, suppress
from datetime import datetime, timezone
from pathlib import Path
from tempfile import TemporaryDirectory
from urllib.parse import urlencode
from urllib.request import Request, urlopen


PART_BYTES = 16 * 1024 * 1024


def upload(archive, url, token):
    def request(method, query="", body=None, content_type="application/octet-stream"):
        headers = {
            "Authorization": f"Bearer {token}",
            "Content-Type": content_type,
            "User-Agent": "FlymeStatusBarSizer-backup/1.0",
        }
        with urlopen(Request(url + query, body, headers, method=method), timeout=120) as response:
            if response.status != 204:
                return json.load(response)

    session = request("POST")
    if session.get("exists"):
        print(f"Backup already exists for {archive.name}")
        return

    query = "?" + urlencode({"uploadId": session["uploadId"]})
    try:
        parts = []
        with archive.open("rb") as source:
            while chunk := source.read(PART_BYTES):
                parts.append(request("PUT", f"{query}&partNumber={len(parts) + 1}", chunk))
        result = request("POST", query, json.dumps(parts).encode(), "application/json")
    except Exception:
        with suppress(OSError):
            request("DELETE", query)
        raise
    print(f"Uploaded {result['key']} ({result['size']} bytes)")


def main():
    source = Path(sys.argv[1]).resolve()
    endpoint = sys.argv[2].rstrip("/")
    credential = Path(os.environ["CREDENTIALS_DIRECTORY"]) / "upload-token"
    token = credential.read_text().strip()
    day = datetime.now(timezone.utc).date().isoformat()

    with TemporaryDirectory(prefix="flyme-icons-", dir="/var/tmp") as temp:
        snapshot = Path(temp) / "icons.sqlite3"
        with closing(sqlite3.connect(source.as_uri() + "?mode=ro", uri=True)) as database:
            with closing(sqlite3.connect(snapshot)) as copy:
                database.backup(copy, pages=256)

        archive = Path(temp) / f"{day}.sqlite3.gz"
        with snapshot.open("rb") as data, gzip.open(archive, "wb", compresslevel=3) as compressed:
            shutil.copyfileobj(data, compressed)
        upload(archive, f"{endpoint}/{archive.name}", token)


if __name__ == "__main__":
    main()
