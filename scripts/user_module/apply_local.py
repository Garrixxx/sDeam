"""Apply only migration 004 to local sdeam, after full private backup and preflight."""
from pathlib import Path
import sys, gzip, re
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'catalog'))
from common import ROOT, connect, snapshot, save_json, now

def main():
    output=ROOT/'target/user-module';output.mkdir(parents=True,exist_ok=True)
    with connect() as conn:
        before=snapshot(conn)
        assert 'friendship' not in before and 'notification' not in before,'Migration 004 already applied or partial; inspect manually'
        with conn.cursor() as cur:
            for table,index,column in [('user','uq_user_1','username'),('user','uq_user_2','email'),('cart','uq_cart_1','user_id')]:
                cur.execute('SELECT COLUMN_NAME,NON_UNIQUE FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name=%s AND index_name=%s',(table,index))
                assert cur.fetchall()==((column,0),),'Required unique constraint missing'
            cur.execute('SELECT password_hash FROM `user`')
            hashes=[r[0] for r in cur.fetchall()]
            assert all(re.fullmatch(r'(?:\{bcrypt\})?\$2[aby]\$\d{2}\$[./A-Za-z0-9]{53}',h) for h in hashes),'Non BCrypt hash found: migrate explicitly before applying'
        backup=output/('before-user-module-'+now().strftime('%Y%m%d-%H%M%S')+'.sql.gz')
        with gzip.open(backup,'wt',encoding='utf-8') as out:
            out.write('-- Private backup; restore to an EMPTY separately selected database.\nSET NAMES utf8mb4;\nSET FOREIGN_KEY_CHECKS=0;\n')
            with conn.cursor() as cur:
                for table in before:
                    cur.execute('SHOW CREATE TABLE `'+table+'`');out.write(cur.fetchone()[1]+';\n')
                    cur.execute('SELECT * FROM `'+table+'`');columns=','.join('`'+c[0]+'`' for c in cur.description)
                    for row in cur.fetchall():out.write('INSERT INTO `'+table+'` ('+columns+') VALUES ('+','.join(conn.escape(v) for v in row)+');\n')
            out.write('SET FOREIGN_KEY_CHECKS=1;\n')
        assert backup.stat().st_size>0
        # MySQL DDL auto-commits. Never retry blindly after partial failure.
        sql=(ROOT/'sql/migrations/004_user_social.sql').read_text(encoding='utf-8')
        with conn.cursor() as cur:
            for statement in sql.split(';'):
                if 'CREATE TABLE' in statement:cur.execute(statement)
        conn.commit();after=snapshot(conn)
        assert all(after[t]==v for t,v in before.items()),'Original tables changed'
        assert len(after)==len(before)+2 and after['friendship']['rows']==after['notification']['rows']==0
        save_json(output/'migration-result.json',{'at':now().isoformat(),'backup':str(backup.relative_to(ROOT)),'originalTablesUnchanged':True,'tablesBefore':len(before),'tablesAfter':len(after),'bcryptUsers':len(hashes)})
        print('Migration 004 applied; original',len(before),'tables unchanged;',len(after),'tables total. Backup:',backup)
if __name__=='__main__':main()
