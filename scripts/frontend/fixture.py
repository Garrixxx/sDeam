
from pathlib import Path
import sys,json,re
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'catalog'))
from common import connect
root=Path(__file__).resolve().parents[2]
db=json.loads((root/'target/frontend-integration/database.json').read_text(encoding='utf-8'))['database']
assert re.fullmatch(r'sdeam_ui_test_[a-f0-9]{12}',db)
with connect(db) as conn:
 with conn.cursor() as c:
  if sys.argv[1]=='own':
   uid=int(sys.argv[2])
   c.execute("INSERT INTO `order`(user_id,total_amount,status,created_at,updated_at) VALUES (%s,100,'PAID',NOW(),NOW())",(uid,));oid=c.lastrowid
   c.execute("INSERT INTO order_item(order_id,product_id,original_price,discount_rate,final_price,purchase_type) VALUES (%s,1000,100,0,100,'SELF')",(oid,));iid=c.lastrowid
   c.execute("INSERT INTO payment(order_id,amount,payment_method,status,created_at,paid_at) VALUES (%s,100,'TEST','SUCCESS',NOW(),NOW())",(oid,))
   c.execute("INSERT INTO library(user_id,product_id,order_item_id,acquired_at) VALUES (%s,1000,%s,NOW())",(uid,iid))
  elif sys.argv[1]=='unown':
   c.execute('DELETE FROM library WHERE user_id=%s AND product_id=1000',(int(sys.argv[2]),))
  elif sys.argv[1]=='notifications':
   uid=int(sys.argv[2])
   for i in range(22):
    c.execute("INSERT INTO notification(receiver_id,type,reference_id,content,is_read,created_at) VALUES (%s,'GIFT_RECEIVED',%s,'测试礼物通知（仅通知夹具，无领取业务）',0,NOW())",(uid,980000+i))
 conn.commit()
