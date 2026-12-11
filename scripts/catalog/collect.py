"""Collect public official Steam metadata and cached supplementary requirements."""
import argparse
import hashlib
import io
import json
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import requests
from PIL import Image
from common import DATA, ROOT, now, save_json

GAMES = [620,400,220,550,570,730,440,413150,105600,367520,1145360,
         504230,391540,250900,646570,588650,268910,1245620,1091500,
         1086940,1174180,292030,377160,582010,814380,40800,960090,
         255710,294100,427520,526870,892970,322330,252490,264710,
         72850,381210,945360,108600,219150]
DLCS = {2138330:1091500,2778580:1245620,1149640:294100,
        1392840:294100,1118010:582010,435870:377160}
CDN = 'https://shared.fastly.steamstatic.com/store_item_assets/'


def session():
    s = requests.Session()
    s.trust_env = False
    s.headers['User-Agent'] = 'sDeam-course-catalog/1.0 (educational local demo)'
    return s


def collect():
    raw = DATA / 'sources'
    raw.mkdir(parents=True, exist_ok=True)
    ids = GAMES + list(DLCS)
    payload = {'ids': [{'appid': i} for i in ids],
               'context': {'language': 'schinese', 'country_code': 'CN', 'steam_realm': 1},
               'data_request': {'include_assets': True, 'include_screenshots': True,
                                'include_release': True, 'include_basic_info': True,
                                'include_full_description': True, 'include_supported_languages': True,
                                'include_purchase_options': True, 'include_tag_count': 12}}
    url = 'https://api.steampowered.com/IStoreBrowseService/GetItems/v1/'
    path = raw / 'official-items-v2.json'
    if not path.exists():
        r = session().get(url, params={'input_json': json.dumps(payload)}, timeout=30)
        r.raise_for_status()
        save_json(path, {'collected_at': now().isoformat(), 'source_url': url,
                         'request': payload, 'data': r.json()})
    official = json.loads(path.read_text(encoding='utf-8'))
    items = official['data']['response']['store_items']
    def supplement(appid):
        path = raw / f'{appid}-supplement.json'
        if path.exists():
            return
        url = f'https://haha1.cn/data/history/{appid}.json'
        try:
            r = session().get(url, timeout=18)
            r.raise_for_status()
            save_json(path, {'source_url': url, 'collected_at': now().isoformat(), 'data': r.json()})
        except (requests.RequestException, ValueError) as error:
            print('Supplement unavailable:', appid, type(error).__name__, flush=True)
    with ThreadPoolExecutor(max_workers=3) as pool:
        list(pool.map(supplement, GAMES))
    manifest = []
    jobs = []
    for index, item in enumerate(items):
        appid = item['appid']
        if item.get('success') != 1 or not item.get('visible'):
            raise ValueError(f'Unavailable official item {appid}')
        product_id = 1000 + ids.index(appid)
        assets = item['assets']
        header = assets['asset_url_format'].replace('${FILENAME}', assets['header'])
        jobs.append((product_id, 'cover.jpg', CDN + header))
        screenshots = []
        if appid in GAMES:
            for group in item.get('screenshots', {}).values():
                if isinstance(group, list):
                    screenshots.extend(group)
            filenames = list(dict.fromkeys(s['filename'] for s in sorted(screenshots, key=lambda x:x['ordinal'])))[:5]
            if len(filenames) < 5:
                raise ValueError(f'Fewer than five screenshots: {appid}')
            for n, filename in enumerate(filenames, 1):
                jobs.append((product_id, f'screenshots/{n}.jpg', CDN + filename))
        manifest.append({'product_id': product_id, 'appid': appid, 'name': item['name'],
                         'product_type': 'GAME' if appid in GAMES else 'DLC',
                         'base_appid': DLCS.get(appid),
                         'official_url': f'https://store.steampowered.com/app/{appid}/',
                         'collected_at': official['collected_at'], 'price_region': 'CN',
                         'official_item': item})
    def download(job):
        pid, relative, url = job
        destination = ROOT / 'src/main/resources/static/uploads/products' / str(pid) / relative
        destination.parent.mkdir(parents=True, exist_ok=True)
        if not destination.exists():
            r = None
            for host in ['shared.fastly.steamstatic.com','shared.akamai.steamstatic.com','shared.fastly.steamstatic.com']:
                try:
                    response = session().get(url.replace('shared.fastly.steamstatic.com',host), timeout=(8, 15))
                    response.raise_for_status()
                    r = response
                    break
                except requests.RequestException:
                    continue
            if r is None:
                print('Image unavailable:', pid, relative, flush=True)
                return None
            im = Image.open(io.BytesIO(r.content))
            im.load()
            if im.width < 400 or im.height < 200:
                raise ValueError('Image too small: ' + url)
            if im.width > 1600:
                im.thumbnail((1600, 1000))
            im.convert('RGB').save(destination, quality=88)
        with Image.open(destination) as im:
            size = im.size
            im.verify()
        return {'product_id': pid, 'source_url': url, 'http_path': f'/uploads/products/{pid}/{relative}',
                'file': destination.relative_to(ROOT).as_posix(), 'size': size,
                'sha256': hashlib.sha256(destination.read_bytes()).hexdigest()}
    save_json(DATA / 'manifest-pending-images.json', manifest)
    with ThreadPoolExecutor(max_workers=12) as pool:
        images = [im for im in pool.map(download, jobs) if im is not None]
    if len(images) != len(jobs):
        raise RuntimeError(f'Only {len(images)}/{len(jobs)} images saved; rerun to resume')
    for item in manifest:
        item['images'] = [im for im in images if im['product_id'] == item['product_id']]
    save_json(DATA / 'manifest.json', manifest)
    print('Collected products/images:', len(manifest), len(images), flush=True)


if __name__ == '__main__':
    collect()
