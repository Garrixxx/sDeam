"""Verify 005 against a restored local backup, optionally apply to the shared schema."""
import argparse
import gzip
import os
from pathlib import Path
import shutil
import subprocess
import sys
import uuid

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'catalog'))
from common import ROOT, connect, now, snapshot


def run(apply):
    folder = ROOT / 'target/transaction'
    folder.mkdir(parents=True, exist_ok=True)
    backup = folder / ('before-005-' + now().strftime('%Y%m%d-%H%M%S') + '.sql.gz')
    test_db = 'sdeam_tx_test_' + uuid.uuid4().hex[:12]
    with connect() as conn:
        old = snapshot(conn)
        if 'order_item_component' in old:
            raise ValueError('005 already applied or incomplete')
        env = dict(os.environ, MYSQL_PWD=conn.password.decode())
        binary = Path(os.environ['ProgramFiles']) / 'MySQL/MySQL Server 8.0/bin'
        opts = ['--host=' + conn.host, '--port=' + str(conn.port), '--user=' + conn.user.decode()]
        with gzip.open(backup, 'wb') as output, subprocess.Popen(
                [str(binary/'mysqldump.exe'), *opts, '--single-transaction', '--no-tablespaces',
                 '--skip-add-drop-table', '--set-gtid-purged=OFF', 'sdeam'],
                env=env, stdout=subprocess.PIPE) as process:
            shutil.copyfileobj(process.stdout, output)
            if process.wait():
                raise RuntimeError('Backup failed')
        with conn.cursor() as cur:
            cur.execute('CREATE DATABASE ' + test_db + ' CHARACTER SET utf8mb4')
        client = [str(binary/'mysql.exe'), *opts, '--default-character-set=utf8mb4']
        with gzip.open(backup, 'rb') as source:
            subprocess.run([*client, test_db], input=source.read(), env=env, check=True)

        def migrate(db):
            with (ROOT/'sql/migrations/005_transactions.sql').open('rb') as source:
                subprocess.run([*client, db], stdin=source, env=env, check=True)
            with connect(db) as migrated, migrated.cursor() as cur:
                after = snapshot(migrated)
                for name, entry in old.items():
                    assert entry['rows'] == after[name]['rows'], name
                cur.execute("""SELECT COUNT(*) FROM order_item i JOIN product p USING(product_id)
                    LEFT JOIN order_item_component c USING(order_item_id)
                    WHERE p.product_type!='BUNDLE' AND (c.component_id IS NULL OR c.final_price!=i.final_price)""")
                assert cur.fetchone()[0] == 0
                print(db, 'historical components:', after['order_item_component']['rows'])
        migrate(test_db)
        print('Verified backup:', backup, 'test schema:', test_db)
        if apply:
            with connect() as check:
                if snapshot(check) != old:
                    raise ValueError('Shared database changed during rehearsal')
            migrate('sdeam')
        (folder/'test-schema.txt').write_text(test_db, encoding='ascii')


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--apply', action='store_true')
    run(parser.parse_args().apply)

