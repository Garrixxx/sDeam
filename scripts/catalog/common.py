"""Local catalog tooling; credentials are read from application.yaml, never logged."""
from pathlib import Path
from datetime import datetime, timezone, timedelta
import hashlib
import json
import re
from urllib.parse import urlparse

import pymysql

ROOT = Path(__file__).resolve().parents[2]
WORK = ROOT / 'target/catalog-work'
DATA = ROOT / 'sql/catalog'
TZ = timezone(timedelta(hours=8))
SEED = 20261209


def now():
    return datetime.now(TZ).replace(microsecond=0)


def connect(database='sdeam'):
    text = (ROOT / 'src/main/resources/application.yaml').read_text(encoding='utf-8')
    def value(key):
        match = re.search(r'^\s*' + key + r':\s*(.+)$', text, re.M)
        if not match:
            raise ValueError('Missing datasource setting: ' + key)
        return match[1].strip().strip('\"\'')
    url = urlparse(value('url').removeprefix('jdbc:'))
    if url.hostname not in ('localhost', '127.0.0.1') or url.path != '/sdeam':
        raise ValueError('This tool only supports the configured local sdeam database')
    return pymysql.connect(host=url.hostname, port=url.port or 3306,
                           user=value('username'), password=value('password'),
                           database=database, charset='utf8mb4', autocommit=False)


def snapshot(connection):
    result = {}
    with connection.cursor() as cursor:
        cursor.execute('SHOW TABLES')
        tables = [row[0] for row in cursor.fetchall()]
        for table in tables:
            cursor.execute('SHOW CREATE TABLE `' + table + '`')
            ddl = cursor.fetchone()[1]
            cursor.execute('SELECT * FROM `' + table + '`')
            rows = sorted(repr(row) for row in cursor.fetchall())
            result[table] = {'rows': len(rows), 'sha256': hashlib.sha256(
                (ddl + repr(rows)).encode()).hexdigest()}
    return result


def save_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2, default=str) + '\n', encoding='utf-8')
