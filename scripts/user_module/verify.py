"""Run full Maven suite against an isolated MySQL schema; never reset sdeam."""
from pathlib import Path
import sys, uuid, subprocess, json
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'catalog'))
from common import ROOT, connect, snapshot
from pymysql.constants import CLIENT

def execute_script(connection, text):
    with connection.cursor() as cursor:
        cursor.execute(text)
        while cursor.nextset(): pass
    connection.commit()

def main():
    db='sdeam_auth_test_'+uuid.uuid4().hex[:12]
    output=ROOT/'target/user-module';output.mkdir(parents=True,exist_ok=True)
    with connect() as local: before=snapshot(local)
    import pymysql, re
    from urllib.parse import urlparse
    config=(ROOT/'src/main/resources/application.yaml').read_text(encoding='utf-8')
    def value(key): return re.search(r'^\s*'+key+r':\s*(.+)$',config,re.M)[1].strip().strip('\"\'')
    url=urlparse(value('url').removeprefix('jdbc:'))
    conn=pymysql.connect(host=url.hostname,port=url.port or 3306,user=value('username'),password=value('password'),charset='utf8mb4',client_flag=CLIENT.MULTI_STATEMENTS)
    try:
        execute_script(conn,(ROOT/'sql/schema.sql').read_text(encoding='utf-8').replace('`sdeam`','`'+db+'`'))
        execute_script(conn,(ROOT/'sql/data.sql').read_text(encoding='utf-8').replace('`sdeam`','`'+db+'`'))
        maven=list((Path.home()/'.m2/wrapper/dists/apache-maven-3.10.1-bin').rglob('mvn.cmd'))[0]
        args=[str(maven),'-Dmaven.repo.local='+str(Path.home()/'.m2/repository'),'-Dspring.datasource.url=jdbc:mysql://localhost:3306/'+db,'test']
        with (output/'maven-test.log').open('w',encoding='utf-8') as log:
            result=subprocess.run(args,cwd=ROOT,stdout=log,stderr=subprocess.STDOUT)
        with connect() as local: after=snapshot(local)
        assert before==after,'Existing database changed during isolated tests'
        (output/'result.json').write_text(json.dumps({'exitCode':result.returncode,'existingDatabaseUnchanged':before==after,'temporaryDatabase':db,'tables':len(before)},indent=2),encoding='utf-8')
        print('Maven exit:',result.returncode,'; full output:',output/'maven-test.log')
        return result.returncode
    finally:
        assert re.fullmatch(r'sdeam_auth_test_[0-9a-f]{12}',db)
        with conn.cursor() as cursor: cursor.execute('DROP DATABASE `'+db+'`')
        conn.close()
if __name__=='__main__': sys.exit(main())
