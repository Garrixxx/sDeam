"""Download reference artwork only; never visits or automates a Steam browser page."""
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
import json
import requests

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'references' / 'assets'
ASSETS.mkdir(exist_ok=True)
games = {'cyberpunk':1091500,'phantom':2138330,'elden':1245620,'rdr':1174180,'hades':1145360,'hollow':367520,'baldur':1086940}
jobs = [(key+'-header.jpg',f'https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/{app}/header.jpg') for key,app in games.items()]
jobs += [('cyberpunk-hero.jpg','https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1091500/library_hero.jpg'),('steam-search-secondary.jpg','https://www.techspot.com/images2/news/bigimage/2020/02/2020-02-26-image.jpg'),('steam-home-secondary.jpg','https://support.exbo.net/uploads/articles/ub8jcVa8b4iRIwPCTepEpa3eSETpeaog.jpg')]
def fetch(job):
    name,url = job
    if (ASSETS/name).exists():
        return {'file':name,'url':url,'bytes':(ASSETS/name).stat().st_size}
    response = requests.get(url,timeout=15)
    response.raise_for_status()
    from PIL import Image
    from io import BytesIO
    im = Image.open(BytesIO(response.content)); im.verify()
    (ASSETS/name).write_bytes(response.content)
    return {'file':name,'url':url,'bytes':len(response.content)}
if __name__ == '__main__':
    with ThreadPoolExecutor(max_workers=6) as pool:
        results=list(pool.map(fetch,jobs))
    (ROOT/'references'/'assets-manifest.json').write_text(json.dumps(results,ensure_ascii=False,indent=2),encoding='utf-8')
    print('Downloaded',len(results),'reference images')
