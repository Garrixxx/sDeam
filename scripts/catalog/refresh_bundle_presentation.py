"""仅更新4个现有组合包的展示字段；不重建目录、不改价格和组成。"""
import json
from common import ROOT,DATA,connect,snapshot,save_json,now
from PIL import Image

def main():
 c=connect(); before=snapshot(c)
 with c.cursor() as q:
  q.execute('SELECT * FROM product ORDER BY product_id'); all_before=q.fetchall()
  q.execute('SELECT product_id,name,short_description,detailed_description FROM product WHERE product_id BETWEEN 1046 AND 1049 AND product_type="BUNDLE" ORDER BY product_id'); old=q.fetchall()
  assert len(old)==4
  backup=ROOT/'target/bundle-presentation-before-20261211.json'
  if not backup.exists(): save_json(backup,old)
  config=json.loads((DATA/'bundle-presentation.json').read_text(encoding='utf-8'))
  statements=['-- 2026-12-11 展示文案局部修正；先备份，不运行reset/catalog初始化。','USE `sdeam`;','START TRANSACTION;']
  try:
   for pid,row in config.items():
    q.execute('SELECT p.name FROM bundle_component b JOIN product p ON p.product_id=b.component_product_id WHERE b.bundle_product_id=%s ORDER BY p.product_id',(int(pid),))
    items=[v[0] for v in q.fetchall()]; assert items
    description='## '+row['name']+'\n\n'+row['short_description']+'\n\n### 此组合包包含\n\n'+'\n'.join('- '+v for v in items)+'\n\n组合包价格按组成商品原价合计应用本包优惠，不叠加单品折扣。\n\n此组合由本站编排；具体内容以上述清单为准。'
    row['detailed_description']=description
    sql='UPDATE product SET name=%s,short_description=%s,detailed_description=%s WHERE product_id=%s AND product_type="BUNDLE"'
    args=(row['name'],row['short_description'],description,int(pid)); statements.append(q.mogrify(sql,args)+';');q.execute(sql,args)
   # 除这4行的3个文本字段外，所有商品列值保持不变。
   q.execute('SELECT * FROM product ORDER BY product_id');after_rows=q.fetchall()
   for a,b in zip(all_before,after_rows):
    assert a[0]==b[0]
    if 1046<=a[0]<=1049: assert a[0:1]+a[4:]==b[0:1]+b[4:]
    else: assert a==b
   after=snapshot(c);assert {k:v for k,v in before.items() if k!='product'}=={k:v for k,v in after.items() if k!='product'}
   c.commit()
  except: c.rollback();raise
  statements+=['COMMIT;']
  (ROOT/'sql/migrations/003_bundle_presentation.sql').write_text('\n'.join(statements)+'\n',encoding='utf-8')
  (DATA/'bundle-presentation.json').write_text(json.dumps(config,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
  q.execute('SELECT p.product_id,p.name,p.product_type,p.status,p.short_description,p.detailed_description,p.cover_url,(SELECT COUNT(*) FROM game_screenshot s WHERE s.game_product_id=p.product_id) FROM product p ORDER BY product_id');rows=q.fetchall()
  q.execute('SELECT p.product_id FROM product p LEFT JOIN game g ON p.product_id=g.product_id LEFT JOIN dlc d ON p.product_id=d.product_id LEFT JOIN bundle b ON p.product_id=b.product_id WHERE (p.product_type="GAME" AND g.product_id IS NULL) OR (p.product_type="DLC" AND d.product_id IS NULL) OR (p.product_type="BUNDLE" AND b.product_id IS NULL)');missing_detail=[r[0] for r in q.fetchall()];assert not missing_detail
  q.execute('SELECT p.product_id,p.status,p.cover_url FROM product p UNION ALL SELECT p.product_id,p.status,s.image_url FROM game_screenshot s JOIN product p ON p.product_id=s.game_product_id');media=q.fetchall()
  missing=[];valid=0
  for pid,status,url in media:
   path=ROOT/'src/main/resources/static'/url.lstrip('/')
   if not path.is_file():missing.append({'product_id':pid,'status':status,'url':url});continue
   with Image.open(path) as image:image.verify()
   valid+=1
  result={'verified_at':now(),'products':len(rows),'on_sale':sum(r[3]=='ON_SALE' for r in rows),'missing_subtype':missing_detail,'empty_descriptions':[r[0] for r in rows if not r[4] or not r[5]],'valid_images':valid,'missing_media':missing,'new_game_screenshots':{r[0]:r[7] for r in rows if r[0]>=1000 and r[2]=='GAME'},'renamed_bundles':config,'other_tables_unchanged':True}
  save_json(ROOT/'docs/acceptance/store/catalog-audit-2026-12-11.json',result)
  print('products',len(rows),'valid images',valid,'missing legacy media',len(missing),'missing detail',missing_detail)
 c.close()
if __name__=='__main__':main()
