"""Create a unique disposable MySQL schema and run the entire Maven test suite.
Requires Python pymysql; application.yaml credentials are never printed.
"""
from pathlib import Path
import sys, uuid, subprocess, json, re
import xml.etree.ElementTree as ET
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'catalog'))
from common import ROOT
from pymysql.constants import CLIENT
import pymysql
from urllib.parse import urlparse

def execute(conn,text):
    with conn.cursor() as cur:
        cur.execute(text)
        while cur.nextset(): pass
    conn.commit()

def main():
    db='sdeam_review_test_'+uuid.uuid4().hex[:12]
    output=ROOT/'target/review';output.mkdir(parents=True,exist_ok=True)
    config=(ROOT/'src/main/resources/application.yaml').read_text(encoding='utf-8')
    def value(key): return re.search(r'^\s*'+key+r':\s*(.+)$',config,re.M)[1].strip().strip('"' + "'")
    url=urlparse(value('url').removeprefix('jdbc:'))
    if url.hostname not in ('localhost','127.0.0.1'): raise ValueError('Local MySQL only')
    conn=pymysql.connect(host=url.hostname,port=url.port or 3306,user=value('username'),password=value('password'),charset='utf8mb4',client_flag=CLIENT.MULTI_STATEMENTS)
    try:
        execute(conn,(ROOT/'sql/schema.sql').read_text(encoding='utf-8').replace('`sdeam`','`'+db+'`'))
        execute(conn,(ROOT/'sql/data.sql').read_text(encoding='utf-8').replace('`sdeam`','`'+db+'`'))
        candidates=list((Path.home()/'.m2/wrapper/dists').rglob('mvn.cmd'))
        maven=next((p for p in candidates if '3.10.1' in str(p)),candidates[0])
        # 不占用其他服务端口；SpringBootTest 默认不启用HTTP服务器，MockMvc不监听端口。
        args=[str(maven),'-o','-Dspring.datasource.url=jdbc:mysql://localhost:3306/'+db,
              '-Dserver.port=0','test']
        with (output/'maven-test.log').open('w',encoding='utf-8') as log:
            result=subprocess.run(args,cwd=ROOT,stdout=log,stderr=subprocess.STDOUT)
        suites=[ET.parse(p).getroot() for p in (ROOT/'target/surefire-reports').glob('TEST-*.xml')]
        report={'suites':[dict(name=s.attrib['name'],tests=int(s.attrib['tests']),failures=int(s.attrib['failures']),errors=int(s.attrib['errors']),skipped=int(s.attrib['skipped'])) for s in suites], 'exitCode':result.returncode,'temporaryDatabase':db,'serverPort':0,
                'productionWrites':False}
        (output/'result.json').write_text(json.dumps(report,indent=2),encoding='utf-8')
        print(json.dumps(report));print('Log:',output/'maven-test.log')
        return result.returncode
    finally:
        assert re.fullmatch(r'sdeam_review_test_[0-9a-f]{12}',db)
        with conn.cursor() as cur: cur.execute('DROP DATABASE `'+db+'`')
        conn.close()
if __name__=='__main__': sys.exit(main())
