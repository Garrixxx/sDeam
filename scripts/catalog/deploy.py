"""Validate in an isolated database, then apply the same transaction when requested."""
import argparse
import gzip
import json
import re
import uuid
from decimal import Decimal

from common import DATA, ROOT, WORK, connect, now, save_json, snapshot

PROTECTED = ['cart','cart_item','order','order_item','payment','refund','gift','library','order_status_history']


def statements(text):
    """Split quoted MySQL statements without splitting descriptions on semicolons."""
    text='\n'.join(line for line in text.splitlines() if not line.lstrip().startswith('--'))
    start=0;quote=None;escape=False
    for i,ch in enumerate(text):
        if escape:escape=False;continue
        if ch=='\\' and quote:escape=True;continue
        if quote:
            if ch==quote:quote=None
        elif ch in "'\"`":quote=ch
        elif ch==';':
            if text[start:i].strip():yield text[start:i].strip()
            start=i+1


def verify(c, plan):
    with c.cursor() as q:
        q.execute("SELECT product_type,COUNT(*) FROM product WHERE status='ON_SALE' GROUP BY product_type")
        assert dict(q.fetchall())=={'GAME':40,'DLC':6,'BUNDLE':4}
        q.execute('SELECT game_product_id,COUNT(*),COUNT(DISTINCT image_url) FROM game_screenshot WHERE game_product_id>=1000 GROUP BY game_product_id')
        rows=q.fetchall();assert len(rows)==40 and all(a==b==5 for _,a,b in rows)
        q.execute('SELECT product_id,COUNT(*),SUM(recommended),ROUND(100*AVG(recommended),2) FROM review WHERE product_id>=1000 GROUP BY product_id')
        actual={row[0]:row[1:] for row in q.fetchall()}
        for row in plan['reviews']:
            assert actual.get(row['product_id'],(0,0,None))==(row['review_count'],row['positive_count'],Decimal(str(row['positive_rate'])) if row['positive_rate'] is not None else None)
        q.execute("SELECT COUNT(*) FROM review r JOIN user u ON u.user_id=r.user_id LEFT JOIN game g ON g.product_id=r.product_id WHERE r.product_id>=1000 AND (r.created_at<=u.created_at OR DATE(r.created_at)<g.release_date OR r.created_at>CONVERT_TZ(UTC_TIMESTAMP(),'+00:00','+08:00') OR r.updated_at<r.created_at)")
        assert q.fetchone()[0]==0
        q.execute('SELECT TABLE_NAME,COLUMN_NAME,REFERENCED_TABLE_NAME,REFERENCED_COLUMN_NAME FROM information_schema.key_column_usage WHERE table_schema=DATABASE() AND REFERENCED_TABLE_NAME IS NOT NULL')
        for table,column,parent,key in q.fetchall():
            q.execute(f'SELECT COUNT(*) FROM `{table}` a LEFT JOIN `{parent}` b ON a.`{column}`=b.`{key}` WHERE a.`{column}` IS NOT NULL AND b.`{key}` IS NULL')
            assert q.fetchone()[0]==0,table


def apply(c,plan):
    with c.cursor() as q:
        q.execute("SET SESSION time_zone='+08:00'")
        q.execute('SELECT COUNT(*) FROM product WHERE product_id>=1000');assert q.fetchone()[0]==0
        for stmt,params in plan['statements']:q.execute(stmt,params or None)
    verify(c,plan)


def main():
    parser=argparse.ArgumentParser();parser.add_argument('--apply-local',action='store_true');args=parser.parse_args()
    plan=json.loads((DATA/'plan.json').read_text(encoding='utf-8'))
    inventory=json.loads((WORK/'inventory-before.json').read_text(encoding='utf-8'))
    root=connect();temp='sdeam_catalog_verify_'+uuid.uuid4().hex[:10]
    try:
        with root.cursor() as q:
            for stmt in statements((ROOT/'sql/schema.sql').read_text(encoding='utf-8').replace('`sdeam`','`'+temp+'`')):q.execute(stmt)
            with gzip.open(ROOT/inventory['backup'],'rt',encoding='utf-8') as f:
                inserts=[s for s in statements(f.read()) if s.startswith('INSERT INTO')]
            tables=re.findall(r'CREATE TABLE `([^`]+)`',(ROOT/'sql/schema.sql').read_text(encoding='utf-8'))
            for table in tables:
                for stmt in inserts:
                    if stmt.startswith('INSERT INTO `'+table+'` '):q.execute(stmt)
        root.commit();apply(root,plan);root.commit()
        print('PASS isolated database: 50 products, 200 screenshots, review aggregates/dates/FKs')
    finally:
        with root.cursor() as q:q.execute('DROP DATABASE IF EXISTS `'+temp+'`')
        root.close()
    if not args.apply_local:return
    c=connect()
    try:
        before=snapshot(c)
        assert before==inventory['tables'],'Local data changed since backup; inspect and back up again'
        with c.cursor() as q:
            saved={}
            for table in ['user','review']:
                q.execute('SELECT * FROM `'+table+'` ORDER BY 1');saved[table]=q.fetchall()
        apply(c,plan)
        after=snapshot(c)
        for table in PROTECTED:assert before[table]==after[table],table
        with c.cursor() as q:
            for table,rows in saved.items():
                q.execute('SELECT * FROM `'+table+'` ORDER BY 1');assert q.fetchall()[:len(rows)]==rows,table
        c.commit()
        save_json(DATA/'deployment.json',{'applied_at':now(),'protected_tables':PROTECTED,'old_user_review_rows_preserved':True,'new_users':plan['new_users'],'review_total':sum(r['review_count'] for r in plan['reviews']),'products':50})
        print('PASS local transaction committed; protected tables and historical users/reviews unchanged')
    except Exception:
        c.rollback();raise
    finally:c.close()


if __name__=='__main__':main()
