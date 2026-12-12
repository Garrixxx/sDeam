"""Real MySQL/Tomcat/Vite/Chrome verification. Requires npm ci, pymysql, Chrome, Java and cached Maven.
Shared sdeam is read only. Random test databases are removed in finally.
"""
from pathlib import Path
import argparse,json,os,re,socket,subprocess,sys,time,uuid
import xml.etree.ElementTree as ET
from urllib.request import urlopen
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'catalog'))
from common import ROOT,connect,snapshot
import pymysql
from pymysql.constants import CLIENT
def execute_script(conn,sql):
    with conn.cursor() as cursor:
        cursor.execute(sql)
        while cursor.nextset():pass
    conn.commit()
def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('--backend-port',type=int,default=18083)
    parser.add_argument('--frontend-port',type=int,default=5176)
    parser.add_argument('--trade', action='store_true', help='Also verify transaction HTTP, concurrency and browser checkout on the clone')
    parser.add_argument('--media-root',type=Path,default=ROOT/'src/main/resources/static')
    args=parser.parse_args()
    out=ROOT/'target/frontend-integration';out.mkdir(parents=True,exist_ok=True)
    evidence=ROOT/'docs/acceptance'/os.environ.get('ACCEPTANCE_SUITE','frontend-user-review');evidence.mkdir(parents=True,exist_ok=True)
    for port in [args.backend_port,args.frontend_port]:
        with socket.socket() as sock:sock.bind(('127.0.0.1',port))
    with connect() as local:before=snapshot(local)
    with connect('mysql') as config:
        connection_args=dict(host=config.host,port=config.port,user=config.user,password=config.password,charset='utf8mb4',client_flag=CLIENT.MULTI_STATEMENTS)
    maven=next((Path.home()/'.m2/wrapper/dists').rglob('mvn.cmd'))
    created=[];processes=[];logs=[];results=[]
    def run(command,name,env=None):
        with (out/(name+'.log')).open('w',encoding='utf-8') as log:
            result=subprocess.run(command,cwd=ROOT,env=env,stdout=log,stderr=subprocess.STDOUT)
        if result.returncode:raise RuntimeError(name+' failed: '+str(out/(name+'.log')))
    def newdb(prefix,clone=False):
        db=prefix+uuid.uuid4().hex[:12]
        with pymysql.connect(**connection_args) as conn:
            if not clone:
                # CREATE DATABASE is first; record immediately for cleanup on later failure
                sql=(ROOT/'sql/schema.sql').read_text(encoding='utf-8').replace('\x60sdeam\x60','\x60'+db+'\x60')
                created.append(db)
                execute_script(conn,sql)
                execute_script(conn,(ROOT/'sql/data.sql').read_text(encoding='utf-8').replace('\x60sdeam\x60','\x60'+db+'\x60'))
            else:
                with connect() as source,source.cursor() as read,conn.cursor() as write:
                    write.execute('CREATE DATABASE \x60'+db+'\x60 CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci');created.append(db)
                    write.execute('USE \x60'+db+'\x60');write.execute('SET FOREIGN_KEY_CHECKS=0')
                    read.execute('SHOW TABLES')
                    for (table,) in read.fetchall():
                        read.execute('SHOW CREATE TABLE \x60'+table+'\x60');write.execute(read.fetchone()[1])
                        read.execute('SHOW COLUMNS FROM \x60'+table+'\x60')
                        cols=[r[0] for r in read.fetchall() if 'GENERATED' not in r[5]]
                        names=','.join('\x60'+c+'\x60' for c in cols)
                        read.execute('SELECT '+names+' FROM \x60'+table+'\x60');rows=read.fetchall()
                        if rows:write.executemany('INSERT INTO \x60'+table+'\x60 ('+names+') VALUES ('+','.join(['%s']*len(cols))+')',rows)
                    write.execute('SET FOREIGN_KEY_CHECKS=1')
                conn.commit()
        return db
    def launch(command,name,env=None,cwd=ROOT):
        log=(out/(name+'.log')).open('w',encoding='utf-8');logs.append(log)
        processes.append(subprocess.Popen(command,cwd=cwd,env=env,stdout=log,stderr=subprocess.STDOUT,creationflags=subprocess.CREATE_NO_WINDOW))
    def ready(url):
        for _ in range(90):
            try:
                with urlopen(url,timeout=1) as response:
                    if response.status==200:return
            except Exception:time.sleep(.5)
        raise RuntimeError('Startup timeout: '+url)
    try:
        for prefix,tests in [('sdeam_auth_test_','!ReviewModuleTest'),('sdeam_review_test_','ReviewModuleTest')]:
            db=newdb(prefix)
            run([str(maven),'-o','-Dmaven.repo.local='+str(Path.home()/'.m2/repository'),'-Dspring.datasource.url=jdbc:mysql://localhost:3306/'+db,'-Dtest='+tests,'test'],prefix)
            report=(out/(prefix+'.log')).read_text(encoding='utf-8',errors='replace')
            results.append({'suite':tests,'result':re.findall(r'Tests run: \d+, Failures: \d+, Errors: \d+, Skipped: \d+',report)[-1]})
        db=newdb('sdeam_ui_test_',clone=True)
        (out/'database.json').write_text(json.dumps({'database':db}),encoding='utf-8')
        xml=ET.parse(ROOT/'target/surefire-reports/TEST-com.example.sdeam.ReviewModuleTest.xml')
        props={p.attrib['name']:p.attrib['value'] for p in xml.findall('./properties/property')}
        origin='http://127.0.0.1:'+str(args.frontend_port)
        launch(['java','-Dspring.devtools.restart.enabled=false','-cp',props['java.class.path'],'com.example.sdeam.SDeamApplication','--server.port='+str(args.backend_port),'--spring.datasource.url=jdbc:mysql://localhost:3306/'+db,'--app.security.allowed-origins='+origin,'--spring.web.resources.static-locations='+args.media_root.resolve().as_uri()+'/'],'backend')
        ready('http://127.0.0.1:'+str(args.backend_port)+'/api/user/csrf')
        env=os.environ.copy();env['API_PROXY_TARGET']='http://127.0.0.1:'+str(args.backend_port);env['STORE_URL']=origin+'/'
        env['ACCEPTANCE_DIR']=evidence.as_uri()+'/'
        env['BACKEND_URL']='http://127.0.0.1:'+str(args.backend_port)
        launch(['cmd','/c','npm.cmd run dev -- --port '+str(args.frontend_port)+' --strictPort'],'frontend',env,ROOT/'frontend')
        ready(origin)
        run(['npm.cmd','--prefix','frontend','test'],'frontend-test')
        run(['npm.cmd','--prefix','frontend','run','build'],'frontend-build')
        run(['node','frontend/tests/user-review-acceptance.mjs'],'browser-user-review',env)
        run(['node','frontend/tests/store-regression.mjs'],'browser-store',env)
        results.append({'browser':'passed','mock':False})
        if args.trade:
            env['TRADE_TEST_DB']=db
            env['TRADE_EVIDENCE_DIR']=str(evidence)
            (ROOT/'target/transaction').mkdir(parents=True,exist_ok=True)
            run([sys.executable,'scripts/transaction/verify.py'],'trade-http',env)
            run(['node','frontend/tests/transaction-acceptance.mjs'],'trade-browser',env)
            results.append({'tradeHTTP':'passed','tradeBrowser':'passed'})
    finally:
        for process in reversed(processes):
            subprocess.run(['taskkill','/PID',str(process.pid),'/T','/F'],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
        for log in logs:log.close()
        with pymysql.connect(**connection_args) as conn,conn.cursor() as cursor:
            for db in created:
                assert re.fullmatch(r'sdeam_(auth|review|ui)_test_[a-f0-9]{12}',db)
                cursor.execute('DROP DATABASE IF EXISTS \x60'+db+'\x60')
        with connect() as local:unchanged=before==snapshot(local)
        results.append({'sharedDatabaseUnchanged':unchanged,'temporaryDatabasesRemoved':len(created)})
        (evidence/'verification.json').write_text(json.dumps(results,ensure_ascii=False,indent=2),encoding='utf-8')
        print(json.dumps(results,ensure_ascii=False))
        if not unchanged:raise RuntimeError('Shared database changed during verification; inspect concurrent development.')
if __name__=='__main__':main()
