"""Read-only inventory and a complete consistent SQL backup before catalog changes."""
import gzip
from common import WORK, connect, now, save_json, snapshot


def main():
    WORK.mkdir(parents=True, exist_ok=True)
    connection = connect()
    try:
        with connection.cursor() as cursor:
            cursor.execute('SET SESSION TRANSACTION ISOLATION LEVEL REPEATABLE READ')
            cursor.execute('START TRANSACTION WITH CONSISTENT SNAPSHOT')
        inventory = snapshot(connection)
        stamp = now().strftime('%Y%m%d-%H%M%S')
        backup = WORK / ('sdeam-before-catalog-' + stamp + '.sql.gz')
        # Restore to an empty database selected by the operator; contains no DROP.
        with gzip.open(backup, 'wt', encoding='utf-8', newline='\n') as out:
            out.write('-- Private local backup. Contains account hashes and business data.\n')
            out.write('SET NAMES utf8mb4;\nSET FOREIGN_KEY_CHECKS=0;\n')
            with connection.cursor() as cursor:
                for table in inventory:
                    cursor.execute('SHOW CREATE TABLE `' + table + '`')
                    out.write(cursor.fetchone()[1] + ';\n')
                    cursor.execute('SELECT * FROM `' + table + '`')
                    columns = ','.join('`' + col[0] + '`' for col in cursor.description)
                    for row in cursor.fetchall():
                        values = ','.join(connection.escape(value) for value in row)
                        out.write('INSERT INTO `' + table + '` (' + columns + ') VALUES (' + values + ');\n')
            out.write('SET FOREIGN_KEY_CHECKS=1;\n')
        with gzip.open(backup, 'rt', encoding='utf-8') as source:
            assert source.read().endswith('SET FOREIGN_KEY_CHECKS=1;\n')
        public = {'captured_at': now().isoformat(), 'tables': inventory,
                  'backup': str(backup.relative_to(WORK.parent.parent)), 'product_references': []}
        with connection.cursor() as cursor:
            cursor.execute("SELECT TABLE_NAME,COLUMN_NAME FROM information_schema.key_column_usage "
                           "WHERE table_schema=DATABASE() AND referenced_table_name='product'")
            for table, column in cursor.fetchall():
                cursor.execute('SELECT `' + column + '`,COUNT(*) FROM `' + table + '` GROUP BY `' + column + '`')
                public['product_references'].append({'table': table, 'column': column, 'counts': cursor.fetchall()})
            cursor.execute('SELECT COUNT(*) FROM review r LEFT JOIN library l '
                           'ON l.user_id=r.user_id AND l.product_id=r.product_id '
                           "JOIN product p ON p.product_id=r.product_id WHERE p.product_type<>'BUNDLE' AND l.library_id IS NULL")
            public['game_dlc_reviews_without_library'] = cursor.fetchone()[0]
        save_json(WORK / 'inventory-before.json', public)
        print('Backup:', public['backup'])
        print('Tables/Users/Reviews/Library/Products:', len(inventory),
              *[inventory[t]['rows'] for t in ('user', 'review', 'library', 'product')])
        print('No database writes performed.')
        connection.rollback()
    finally:
        connection.close()


if __name__ == '__main__':
    main()
