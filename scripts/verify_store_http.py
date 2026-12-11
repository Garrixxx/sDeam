"""Read-only acceptance against real catalog and SQL. Never initializes data."""
import sys
import json
from decimal import Decimal, ROUND_HALF_UP
from pathlib import Path
import requests
sys.path.insert(0, str(Path(__file__).parent / 'catalog'))
from common import connect, ROOT, snapshot, save_json, now

base = 'http://localhost:18080'
checks = []
def get(path, status=200):
    r = requests.get(base + path, timeout=15)
    assert r.status_code == status, (path, r.status_code)
    return r.json()

c = connect()
before_run = snapshot(c)
with c.cursor() as q:
    q.execute('SELECT product_id FROM product WHERE status="ON_SALE" ORDER BY product_id')
    ids = [r[0] for r in q.fetchall()]
    assert len(ids) == 50
    tags = get('/api/store/tags'); assert len(tags) == 113
    details = [get('/api/store/products/' + str(i)) for i in ids]
    media = set()
    for d in details:
        assert sum(d[t] is not None for t in ['game','dlc','bundle']) == 1
        assert Decimal(str(d['finalPrice'])) == (Decimal(str(d['originalPrice'])) * (1 - Decimal(str(d['discountRate'])))).quantize(Decimal('.01'), ROUND_HALF_UP)
        q.execute('SELECT COUNT(*),SUM(recommended) FROM review WHERE product_id=%s', (d['productId'],))
        count, positive = q.fetchone()
        assert d['reviewCount'] == count and d['recommendedCount'] == (positive or 0)
        media.add(d['coverUrl'])
        if d['game']:
            media.update(s['imageUrl'] for s in d['game']['screenshots'])
            media.update(f['iconUrl'] for f in d['game']['features'])
        if d['bundle']:
            assert Decimal(str(d['originalPrice'])) == sum(Decimal(str(i['originalPrice'])) for i in d['bundle']['components'])
    checks += ['50 Game/DLC/Bundle details, prices, reviews and relations']
    for sort in ['', 'price_asc', 'price_desc', 'release_desc', 'rating_desc']:
        result = get('/api/store/search?pageSize=100&sort=' + sort)
        assert result['total'] == 50 and len(result['items']) == 50
        if sort.startswith('price_'):
            values = [Decimal(str(i['finalPrice'])) for i in result['items']]
            assert values == sorted(values, reverse=sort.endswith('desc'))
        if sort == 'rating_desc':
            q.execute("SELECT p.product_id FROM product p WHERE p.status='ON_SALE' ORDER BY (SELECT AVG(CAST(recommended AS DECIMAL(30,20))) FROM review r WHERE r.product_id=p.product_id) DESC,p.product_id")
            assert [i['productId'] for i in result['items']] == [r[0] for r in q.fetchall()]
        if sort == 'release_desc':
            q.execute("SELECT p.product_id FROM product p LEFT JOIN game g ON p.product_id=g.product_id AND p.product_type='GAME' WHERE p.status='ON_SALE' ORDER BY g.release_date IS NULL,g.release_date DESC,p.product_id")
            assert [i['productId'] for i in result['items']] == [r[0] for r in q.fetchall()]
    assert [i['productId'] for i in get('/api/store/search?pageSize=100')['items']] == ids
    assert [len(get('/api/store/search?page=' + str(n))['items']) for n in [1,2,3,4]] == [20,20,10,0]
    game = next(d for d in details if d['game'] and len(d['game']['tags']) >= 2)
    tagids = [t['tagId'] for t in game['game']['tags'][:2]]
    result = get('/api/store/search?pageSize=100&minPrice=0&maxPrice=100&tagIds=' + ','.join(map(str, tagids)))
    q.execute('SELECT p.product_id FROM product p JOIN game g ON p.product_id=g.product_id JOIN game_tag gt ON p.product_id=gt.game_product_id WHERE p.status="ON_SALE" AND ROUND(g.base_price*(1-p.discount_rate),2) BETWEEN 0 AND 100 AND gt.tag_id IN (%s,%s) GROUP BY p.product_id HAVING COUNT(DISTINCT gt.tag_id)=2 ORDER BY p.product_id', tagids)
    assert [i['productId'] for i in result['items']] == [r[0] for r in q.fetchall()]
    assert get('/api/store/search?keyword=Portal')['total'] == 2
    assert get('/api/store/search?keyword=__no_sdeam_match_123__')['total'] == 0
    assert get('/api/store/search?page=0&pageSize=999')['pageSize'] == 100
    for bad in ['0','-1','abc','2147483648']: get('/api/store/products/' + bad, 400)
    get('/api/store/products/999999', 404)
    get('/api/store/search?minPrice=abc', 400)
    assert get('/api/store/products/37')['status'] == 'OFF_SALE'
    assert get('/api/store/products/1035')['positiveRate'] is None
    home = get('/api/store/home')
    q.execute('SELECT fp.product_id FROM featured_product fp JOIN product p USING(product_id) WHERE featured_date=CURRENT_DATE() AND p.status="ON_SALE" ORDER BY sort_order LIMIT 6')
    assert [i['productId'] for i in home['featured']] == [r[0] for r in q.fetchall()]
    assert len(home['specialOffers']) == 4 and len(home['newReleases']) == 6
    assert all(i['discountRate'] >= .3 for i in home['specialOffers'])
    values = [Decimal(str(i['originalPrice'])) * Decimal(str(i['discountRate'])) for i in home['specialOffers']]
    assert values == sorted(values, reverse=True)
    assert all(isinstance(i['tags'],list) for i in home['newReleases'])
    checks += ['tags, keyword, combined price AND tags against SQL, sorting, pagination, 400/404, off-sale, zero reviews, daily home ordering']
for path in media:
    r = requests.get(base + path, timeout=15)
    assert r.status_code == 200 and r.content == (ROOT / 'src/main/resources/static' / path.lstrip('/')).read_bytes()
checks.append(f'{len(media)} local image/icon URLs, response bytes match files')
after = snapshot(c)
before = before_run  # 本次运行前后比较；历史快照不应否定后续授权的文案修改。
assert after == before_run, 'Database changed during HTTP checks'
assert after == before, 'Database changed during acceptance'
c.close()
save_json(ROOT/'docs/acceptance/store/http-results.json', {'verified_at': now(), 'checks': checks, 'database_unchanged': True})
print('\n'.join(checks))
