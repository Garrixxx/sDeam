"""Run real HTTP and database assertions on the restored transaction test schema."""
import json
import os
import re
import sys
import time
import uuid
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from threading import Barrier
import requests

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'catalog'))
from common import ROOT, connect

BASE = os.environ['BACKEND_URL'] + '/api/'
assert re.fullmatch(r'http://127\.0\.0\.1:\d+/api/', BASE)
DB = os.environ['TRADE_TEST_DB']
assert re.fullmatch(r'sdeam_ui_test_[a-f0-9]{12}', DB)
results = []
password = 'Trade-test-9843'


def sql(statement, *args):
    with connect(DB) as con, con.cursor() as cur:
        cur.execute(statement, args)
        rows = cur.fetchall()
        con.commit()
        return rows


def scalar(statement, *args):
    return sql(statement, *args)[0][0]


class Client:
    def __init__(self):
        self.session = requests.Session()
        self.name = 'tx' + uuid.uuid4().hex[:12]
        self.csrf()
        self.call('POST', 'user/register', json={'username': self.name, 'email': self.name+'@example.invalid', 'password': password})
        self.call('POST', 'user/login', data={'username': self.name, 'password': password})
        self.csrf()
        self.id = self.call('GET', 'user/me')['userId']
        assert scalar('SELECT COUNT(*) FROM user WHERE user_id=%s AND username=%s', self.id, self.name) == 1

    def csrf(self):
        token = self.session.get(BASE+'user/csrf', timeout=10).json()
        self.session.headers[token['headerName']] = token['token']

    def call(self, method, path, expect=None, **kwargs):
        response = self.session.request(method, BASE+path, timeout=55, **kwargs)
        if expect:
            assert response.status_code in expect, (path, response.status_code, response.text[:500])
            return response.status_code
        assert response.ok, (path, response.status_code, response.text[:500])
        return response.json() if response.content else None

    def get(self, path):
        return self.call('GET', 'trade/'+path)

    def post(self, path, body=None, expect=None):
        return self.call('POST', 'trade/'+path, json=body, expect=expect)

    def add(self, product, target=None, expect=None):
        return self.post('cart/items', {'productId':product, 'purchaseType':'GIFT' if target else 'SELF', 'recipientId':target}, expect)

    def confirm(self):
        preview = self.get('checkout')
        return dict(snapshot=preview['snapshot'], requestKey=uuid.uuid4().hex, paymentMethod='WECHAT')

    def order(self):
        return self.post('orders', self.confirm())['orderId']

    def pay(self, order, expect=None):
        return self.post(f'orders/{order}/pay', expect=expect)

    def buy(self, product, target=None):
        self.add(product,target)
        order=self.order()
        self.pay(order)
        return order

    def clear(self):
        self.call('DELETE','trade/cart')


def race(first, second):
    gate = Barrier(2)
    def run(action):
        gate.wait(timeout=5)
        return action()
    with ThreadPoolExecutor(2) as pool:
        calls = [pool.submit(run, action) for action in (first, second)]
        return [future.result() for future in calls]


def done(name):
    results.append(name)
    print('PASS', name, flush=True)


def remaining_cases():
    a,b,c=Client(),Client(),Client()
    sql("INSERT INTO friendship(requester_id,receiver_id,status,created_at) VALUES(%s,%s,'ACCEPTED',NOW())",a.id,b.id)
    games=[r[0] for r in sql("SELECT product_id FROM product WHERE product_type='GAME' AND status='ON_SALE' ORDER BY product_id LIMIT 8")]
    g,h,j,k,m,n,p,q=games
    # Existing imported users can legitimately lack their first cart.
    sql("DELETE FROM cart WHERE user_id=%s",c.id)
    c.add(h)
    c.clear()
    a.add(g,b.id)
    gift_order=a.order()
    b.add(g)
    own_order=b.order()
    assert sorted(race(lambda:a.pay(gift_order,[200,409]),lambda:b.pay(own_order,[200,409])))==[200,409]
    reserved=scalar("SELECT COUNT(*) FROM gift JOIN order_item USING(order_item_id) WHERE order_id=%s",gift_order)
    owned=scalar("SELECT COUNT(*) FROM library WHERE product_id=%s AND user_id=%s",g,b.id)
    assert reserved+owned==1
    done('gift versus independent purchase; legacy missing cart')
    a.buy(h,b.id)
    gift=next(x for x in b.get('gifts') if x['status']=='PENDING' and x['name']==scalar("SELECT name FROM product WHERE product_id=%s",h))
    values=race(lambda:b.post(f"gifts/{gift['giftId']}/accept",expect=[204]),lambda:b.add(h,expect=[409]))
    assert values==[204,409] and scalar("SELECT COUNT(*) FROM library WHERE product_id=%s AND user_id=%s",h,b.id)==1
    a.clear()
    a.add(j)
    old=a.order()
    a.add(k)
    req=a.confirm()
    new,paid=race(lambda:a.post('orders',req),lambda:a.pay(old,[200,409]))
    assert [i['productId'] for i in new['items']]==[k]
    assert (a.get(f'orders/{old}')['status']=='PAID')==(paid==200)
    assert a.get(f"orders/{new['orderId']}")['status']=='PENDING_PAYMENT'
    done('gift claim versus self purchase; replace versus previous payment')
    a.clear()
    a.add(m)
    req=a.confirm()
    new,a_status=race(lambda:a.post('orders',req,[200,409]),lambda:a.add(n,expect=[204]))
    assert a_status==204
    cart={i['productId'] for i in a.get('cart')['items']}
    assert n in cart and ((m in cart)==(new==409))
    a.clear()
    a.add(q)
    old=a.order()
    a.add(n)
    req=a.confirm()
    fault='tx_order_'+uuid.uuid4().hex[:10]
    sql(f"CREATE TRIGGER {fault} BEFORE INSERT ON order_item_component FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='injected create failure'")
    try:
        a.post('orders',req,[500])
        assert a.get(f'orders/{old}')['status']=='PENDING_PAYMENT'
        assert n in [i['productId'] for i in a.get('cart')['items']]
    finally:
        sql('DROP TRIGGER '+fault)
    done('cart mutation versus creation; failed replacement preserves old order')
    a.clear()
    a.add(p,b.id)
    order=a.order()
    trigger='tx_notify_'+uuid.uuid4().hex[:10]
    sql(f"CREATE TRIGGER {trigger} BEFORE INSERT ON notification FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='injected gift failure'")
    try:
        a.pay(order,[500])
        assert a.get(f'orders/{order}')['status']=='PENDING_PAYMENT'
        assert not sql("SELECT gift_id FROM gift JOIN order_item USING(order_item_id) WHERE order_id=%s",order)
    finally:
        sql('DROP TRIGGER '+trigger)
    a.pay(order)
    gift=b.get('gifts')[0]
    race(lambda:b.post(f"gifts/{gift['giftId']}/decline"),lambda:b.post(f"gifts/{gift['giftId']}/decline"))
    assert scalar("SELECT SUM(amount) FROM refund WHERE order_item_id=%s",gift['orderItemId'])==scalar("SELECT final_price FROM order_item WHERE order_item_id=%s",gift['orderItemId'])
    done('notification rollback and idempotent decline refunds')
    a.clear()
    order=a.buy(m)
    lib=next(i for i in a.get('library') if i['productId']==m)
    review={'productId':m,'recommended':True,'content':'Transaction review'}
    race(lambda:a.call('POST','review',expect=[201,403],json=review),lambda:a.post(f"library/{lib['libraryId']}/refund"))
    assert not sql("SELECT 1 FROM library WHERE library_id=%s",lib['libraryId'])
    a.call('POST','review',expect=[403],json=review)
    a.buy(m)
    own=next(i for i in a.get('library') if i['productId']==m)
    saved=a.call('GET',f'review/mine?productId={m}').get('review')
    if not saved:
        saved=a.call('POST','review',json=review)
    path="review/"+str(saved['reviewId'])
    race(lambda:a.call('PUT',path,expect=[200,403],json=review),lambda:a.post(f"library/{own['libraryId']}/refund"))
    a.call('PUT',path,expect=[403],json=review)
    a.call('DELETE',path,expect=[204])
    done('review creation and update versus refund; deletion after refund')
    free=scalar("SELECT g.product_id FROM game g JOIN product USING(product_id) WHERE status='ON_SALE' AND base_price=0 LIMIT 1")
    fresh=Client()
    order=fresh.buy(free)
    assert fresh.get(f'orders/{order}')['totalAmount']==0
    dlc=scalar("SELECT product_id FROM product WHERE status='ON_SALE' AND product_type='DLC' LIMIT 1")
    fresh.buy(dlc)
    lib=fresh.get('library')[0]
    fresh.post(f"library/{lib['libraryId']}/refund",expect=[409])
    done('zero payment and DLC without base game')
    a.clear()
    bundle=scalar("SELECT product_id FROM product WHERE status='ON_SALE' AND product_type='BUNDLE' LIMIT 1")
    base=scalar("SELECT component_product_id FROM bundle_component WHERE bundle_product_id=%s LIMIT 1",bundle)
    buyer=Client()
    buyer.add(bundle)
    buyer.add(base)
    buyer.call('GET','trade/checkout',expect=[409])
    buyer.clear()
    order=buyer.buy(bundle)
    lib=next(l for l in buyer.get('library') if l['productType']=='GAME')
    price=lib['finalPrice']
    current=scalar('SELECT base_price FROM game WHERE product_id=%s',lib['productId'])
    try:
        sql('UPDATE game SET base_price=base_price+5 WHERE product_id=%s',lib['productId'])
        buyer.post(f"library/{lib['libraryId']}/refund")
        assert float(scalar('SELECT amount FROM refund WHERE component_id=%s',lib['componentId']))==price
    finally:
        sql('UPDATE game SET base_price=%s WHERE product_id=%s',current,lib['productId'])
    done('overlapping bundle rejected; single game refund uses historical allocation')
    a.clear()
    a.add(n)
    req=a.confirm()
    sql("UPDATE product SET status='OFF_SALE' WHERE product_id=%s",n)
    try:
        a.post('orders',req,[409])
        assert a.get('cart')['items'][0]['problem']
    finally:
        sql("UPDATE product SET status='ON_SALE' WHERE product_id=%s",n)
    done('off-sale cart item retained and checkout blocked')
    second_buyer=Client()
    recipient=Client()
    sql("INSERT INTO friendship(requester_id,receiver_id,status,created_at) VALUES(%s,%s,'ACCEPTED',NOW())",second_buyer.id,recipient.id)
    recipient.buy(base)
    second_buyer.post('cart/items',{'productId':bundle,'purchaseType':'GIFT'})
    row=second_buyer.get('cart')['items'][0]
    second_buyer.call('GET','trade/checkout',expect=[409])
    second_buyer.call('PUT',f"trade/cart/items/{row['cartItemId']}",json={'purchaseType':'GIFT','recipientId':recipient.id})
    gift_preview=second_buyer.get('checkout')['items'][0]
    assert len(gift_preview['components'])==len(row['components'])-1
    req=second_buyer.confirm()
    price=scalar("SELECT discount_rate FROM product WHERE product_id=%s",bundle)
    try:
        sql("UPDATE product SET discount_rate=IF(discount_rate=0.1234,0.2345,0.1234) WHERE product_id=%s",bundle)
        second_buyer.post('orders',req,[409])
        assert not second_buyer.get('orders')['items']
    finally:
        sql("UPDATE product SET discount_rate=%s WHERE product_id=%s",price,bundle)
    order=second_buyer.order()
    second_buyer.pay(order)
    gift=recipient.get('gifts')[0]
    recipient.post(f"gifts/{gift['giftId']}/decline")
    detail=second_buyer.get(f'orders/{order}')
    assert detail['status']=='PAID' and len(detail['items'][0]['refunds'])==len(gift_preview['components'])
    assert scalar("SELECT SUM(amount) FROM refund WHERE order_item_id=%s",gift['orderItemId'])==scalar("SELECT final_price FROM order_item WHERE order_item_id=%s",gift['orderItemId'])
    second_buyer.call('GET',f'trade/library/{recipient.get("library")[0]["libraryId"]}',expect=[404])
    recipient.call('GET',f'trade/orders/{order}',expect=[404])
    done('recipient-specific bundle pricing, stale preview, itemized decline and account isolation')
    a.clear()
    a.add(n)
    order=a.order()
    # Hold the common mutex until both the scheduler and HTTP payment are waiting on it.
    with ThreadPoolExecutor(1) as pool, connect(DB) as guard, guard.cursor() as cur:
        cur.execute("SELECT user_id FROM user WHERE user_id=%s FOR UPDATE",(a.id,))
        try:
            sql("UPDATE `order` SET created_at=NOW()-INTERVAL 16 MINUTE WHERE order_id=%s",order)
            pending=pool.submit(lambda:a.pay(order,[200,409]))
            until=time.monotonic()+40
            while time.monotonic()<until:
                waiting=scalar("""SELECT COUNT(DISTINCT w.REQUESTING_THREAD_ID)
                    FROM performance_schema.data_lock_waits w JOIN performance_schema.data_locks l
                    ON l.ENGINE_LOCK_ID=w.BLOCKING_ENGINE_LOCK_ID
                    WHERE l.OBJECT_SCHEMA=%s AND l.OBJECT_NAME='user' AND l.LOCK_DATA=%s""",DB,str(a.id))
                if waiting>=2:
                    break
                time.sleep(.2)
            assert waiting>=2,'No overlapping expiry and payment lock wait observed'
        finally:
            guard.rollback()
        pending.result()
    assert a.get(f'orders/{order}')['status']=='CANCELLED'
    assert scalar("SELECT COUNT(*) FROM order_status_history WHERE order_id=%s AND status='CANCELLED'",order)==1
    done('observed simultaneous scheduler and payment waits; one timeout restoration')
    assert scalar("SELECT COUNT(*) FROM cart_item JOIN cart USING(cart_id) WHERE user_id=%s AND product_id=%s",a.id,n)==1


def main():
    a,b,c = Client(),Client(),Client()
    shared_nickname = '同名玩家'
    for client in (a,b,c):
        assert client.call('PUT', 'user/profile', json={'nickname':shared_nickname})['nickname'] == shared_nickname
    for x,y in [(a,b),(c,b),(a,c)]:
        sql("INSERT INTO friendship(requester_id,receiver_id,status,created_at) VALUES(%s,%s,'ACCEPTED',NOW())",x.id,y.id)
    products=[r[0] for r in sql("SELECT product_id FROM product WHERE product_type='GAME' AND status='ON_SALE' ORDER BY product_id LIMIT 10")]
    g,h,j,k,m,n,*_=products
    assert sorted(race(lambda:a.add(g,expect=[204,409]),lambda:a.add(g,expect=[204,409])))==[204,409]
    request=a.confirm()
    assert scalar('SELECT COUNT(*) FROM `order` WHERE user_id=%s',a.id)==0
    orders=race(lambda:a.post('orders',request),lambda:a.post('orders',request))
    order=orders[0]['orderId']
    assert orders[1]['orderId']==order and not a.get('cart')['items']
    race(lambda:a.pay(order),lambda:a.pay(order))
    assert scalar("SELECT COUNT(*) FROM payment WHERE order_id=%s AND status='SUCCESS'",order)==1
    lib=a.get('library')
    assert len(lib)==1 and lib[0]['playtimeMinutes']==0
    a.add(g,expect=[409])
    assert scalar("""SELECT COUNT(*) FROM library l JOIN order_item i USING(order_item_id)
                   JOIN payment p USING(order_id) WHERE i.order_id=%s AND p.paid_at<=l.acquired_at""",order)==1
    done('read-only preview, duplicate cart/create/pay, self ownership')
    original=lib[0]['libraryId']
    for minutes,eligible in [(119,True),(121,False),(120,True)]:
        sql('UPDATE library SET playtime_minutes=%s WHERE library_id=%s',minutes,original)
        assert (a.get(f'library/{original}').get('refundProblem') is None)==eligible
    statuses=race(lambda:a.post(f'library/{original}/refund',expect=[204,404]),lambda:a.post(f'library/{original}/refund',expect=[204,404]))
    assert sorted(statuses)==[204,404]
    a.buy(g)
    a.post(f'library/{original}/refund',expect=[404])
    done('119/120/121 minute boundaries, duplicate refund, repurchase and stale refund')
    a.add(h)
    old=a.order()
    a.add(j)
    new=a.order()
    assert a.get(f'orders/{old}')['status']=='CANCELLED'
    assert [i['productId'] for i in a.get('cart')['items']]==[h]
    assert [i['productId'] for i in a.get(f'orders/{new}')['items']]==[j]
    a.post(f'orders/{new}/cancel')
    assert {i['productId'] for i in a.get('cart')['items']}=={h,j}
    a.clear()
    a.add(h)
    old=a.order()
    sql("UPDATE `order` SET created_at=NOW()-INTERVAL 16 MINUTE WHERE order_id=%s",old)
    assert a.pay(old)['status']=='CANCELLED'
    done('replace pending order, cart restoration, active timeout')
    a.clear()
    a.add(h)
    old=a.order()
    race(lambda:a.pay(old,[200,409]),lambda:a.post(f'orders/{old}/cancel',expect=[204,409]))
    paid=a.get(f'orders/{old}')['status']=='PAID'
    assert bool(sql('SELECT 1 FROM library WHERE user_id=%s AND product_id=%s',a.id,h))==paid
    assert bool(a.get('cart')['items'])!=paid
    a.clear()
    done('payment versus cancellation')
    a.add(j,b.id)
    first=a.order()
    c.add(j,b.id)
    second=c.order()
    assert sorted(race(lambda:a.pay(first,[200,409]),lambda:c.pay(second,[200,409])))==[200,409]
    gift=b.get('gifts')[0]
    winner = a if gift['senderId'] == a.id else c
    assert gift['senderName'] == winner.name and gift['recipientName'] == b.name
    assert gift['senderNickname'] == gift['recipientNickname'] == shared_nickname
    receipt = winner.get(f"orders/{first if winner is a else second}")
    assert receipt['items'][0]['recipientNickname'] == shared_nickname
    assert receipt['items'][0]['recipientId'] == b.id
    b.add(j,expect=[409])
    assert scalar("SELECT COUNT(*) FROM notification WHERE receiver_id=%s AND reference_id=%s AND type='GIFT_RECEIVED'",b.id,gift['giftId'])==1
    path=f"gifts/{gift['giftId']}/"
    assert sorted(race(lambda:b.post(path+'accept',expect=[204,409]),lambda:b.post(path+'decline',expect=[204,409])))==[204,409]
    state=b.get('gifts')[0]['status']
    assert bool(sql('SELECT 1 FROM library WHERE user_id=%s AND product_id=%s',b.id,j))==(state=='ACCEPTED')
    done('competing senders, gift reservation, notification and accept versus decline')
    a.buy(k,b.id)
    gift=b.get('gifts')[0]
    race(lambda:b.post(f"gifts/{gift['giftId']}/accept"),lambda:b.post(f"gifts/{gift['giftId']}/accept"))
    assert b.get('library')[0]['refundProblem']
    done('duplicate acceptance and gift refund exclusion')
    bundle=scalar("SELECT product_id FROM product WHERE product_type='BUNDLE' AND status='ON_SALE' ORDER BY product_id LIMIT 1")
    parts=sql("SELECT component_product_id FROM bundle_component WHERE bundle_product_id=%s ORDER BY component_product_id",bundle)
    buyer=Client()
    buyer.buy(parts[0][0])
    buyer.add(bundle)
    preview=buyer.get('checkout')
    assert len(preview['items'][0]['components'])==len(parts)-1
    order=buyer.order()
    buyer.pay(order)
    buyer.add(bundle,expect=[409])
    assert scalar('SELECT SUM(c.final_price) FROM order_item_component c JOIN order_item i USING(order_item_id) WHERE i.order_id=%s',order)==scalar('SELECT total_amount FROM `order` WHERE order_id=%s',order)
    done('dynamic bundle component snapshot, totals and all-owned restriction')
    a.clear()
    a.add(n)
    fault='tx_test_'+uuid.uuid4().hex[:10]
    sql(f"CREATE TRIGGER {fault} BEFORE INSERT ON library FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='transaction rollback test'")
    try:
        order=a.order()
        a.pay(order,[500])
        assert a.get(f'orders/{order}')['status']=='PENDING_PAYMENT'
        assert scalar('SELECT status FROM payment WHERE order_id=%s',order)=='PENDING'
        assert not sql('SELECT 1 FROM library WHERE user_id=%s AND product_id=%s',a.id,n)
    finally:
        sql('DROP TRIGGER '+fault)
    a.pay(order)
    done('injected grant failure rolls back payment; retry succeeds')
    remaining_cases()
    (ROOT/'target/transaction/browser-user.json').write_text(json.dumps({'username':c.name,'password':password,'product':m,'selfProduct':n,'friend':b.name,'nickname':shared_nickname}),encoding='utf8')
    evidence=Path(os.environ.get('TRADE_EVIDENCE_DIR', ROOT/'docs/acceptance/transaction'))
    evidence.mkdir(parents=True,exist_ok=True)
    (evidence/'http-results.json').write_text(json.dumps(results,indent=2),encoding='utf8')


if __name__=='__main__':
    main()
