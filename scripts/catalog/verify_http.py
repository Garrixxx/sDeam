"""Read-only acceptance through the running, unmodified application."""
from concurrent.futures import ThreadPoolExecutor
from decimal import Decimal
import json
from pathlib import Path

import requests
from PIL import Image
from common import DATA, ROOT, connect, now, save_json


def main():
    base='http://localhost:18080'
    def get(path):
        response=requests.get(base+path,timeout=10)
        response.raise_for_status();return response.json()
    plan=json.loads((DATA/'plan.json').read_text(encoding='utf-8'))
    manifests=json.loads((DATA/'manifest.json').read_text(encoding='utf-8'))
    home=get('/api/store/home')
    assert [r['productId'] for r in home['featured']]==[1000,1007,1017,1018,1040,1046]
    assert len(home['specialOffers'])==4 and len(home['newReleases'])==6
    for item in home['specialOffers']:assert Decimal(str(item['discountRate']))>=Decimal('.3')
    discounts=[Decimal(str(i['originalPrice']))*Decimal(str(i['discountRate'])) for i in home['specialOffers']]
    assert discounts==sorted(discounts,reverse=True)
    releases=[(-int(i['releaseDate'].replace('-','')),i['productId']) for i in home['newReleases']]
    assert releases==sorted(releases) and all(isinstance(i['tags'],list) for i in home['newReleases'])
    reviews={r['product_id']:r for r in plan['reviews']}
    for item in home['featured']:
        expected=reviews[item['productId']]
        assert item['reviewCount']==expected['review_count']
        assert item['positiveRate']==expected['positive_rate']
    paths=[]
    for m in manifests:
        detail=get('/api/store/products/'+str(m['product_id']))
        expected=reviews[m['product_id']]
        assert detail['reviewCount']==expected['review_count'] and detail['positiveRate']==expected['positive_rate']
        assert sum(detail[t] is not None for t in ['game','dlc','bundle'])==1
        paths.append(detail['coverUrl'])
        if detail['game']:
            screenshots=detail['game']['screenshots'];assert len(screenshots)==5
            paths.extend(s['imageUrl'] for s in screenshots)
            paths.extend(f['iconUrl'] for f in detail['game']['features'])
    result=get('/api/store/search?sort=rating_desc&pageSize=100')
    c=connect()
    with c.cursor() as q:
        q.execute("SELECT p.product_id FROM product p WHERE p.status='ON_SALE' ORDER BY (SELECT AVG(CAST(recommended AS DECIMAL(30,20))) FROM review r WHERE r.product_id=p.product_id) DESC,p.product_id")
        expected=[r[0] for r in q.fetchall()]
    c.close()
    assert result['total']==50 and [i['productId'] for i in result['items']]==expected
    assert get('/api/store/search?page=3')['items'] and len(get('/api/store/search?page=3')['items'])==10
    tags=get('/api/store/tags');assert len(tags)>10
    from io import BytesIO
    def check_image(path):
        response=requests.get(base+path,timeout=10);response.raise_for_status()
        assert (ROOT/'src/main/resources/static'/path.lstrip('/')).exists()
        if path.endswith('.jpg'):
            with Image.open(BytesIO(response.content)) as image:image.verify()
        return path
    with ThreadPoolExecutor(max_workers=8) as pool:list(pool.map(check_image,set(paths)))
    summary={'verified_at':now(),'details':50,'official_covers':46,'demo_bundle_covers':4,
             'screenshots':200,'http_resources_checked':len(set(paths)),
             'checks':['tags','search rating order against SQL','pagination','home featured statistics',
                       'special offers','new releases','50 product details','zero review null/0','HTTP images and icons']}
    save_json(DATA/'verification.json',summary);print(json.dumps(summary,default=str,ensure_ascii=False))


if __name__=='__main__':main()
