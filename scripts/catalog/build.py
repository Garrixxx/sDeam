"""Build a transaction-only catalog migration and deterministic course reviews."""
import itertools
import json
import random
import re
import shutil
from datetime import datetime, timedelta
from decimal import Decimal

import bcrypt
import pymysql.converters
from common import DATA, ROOT, SEED, TZ, connect, now, save_json
from collect import GAMES

# Editorial impressions are fictional course feedback, never Steam user quotations.
TOPICS = '''传送门与动量解谜|空间推理|反复卡在实验室
传送门的空间连接|物理谜题|流程偏短
物理互动与重力枪|线性叙事|老式引导
四人合作打感染者|团队配合|重复跑图
英雄技能与装备组合|团队决策|新手学习负担
经济局与枪线控制|竞技对抗|匹配沟通压力
不同兵种的团队分工|职业配合|老玩家实力差距
种田钓鱼与小镇关系|日常经营|重复浇水
挖掘建造与装备探索|沙盒成长|物品合成负担
圣巢地图与近战探索|地图连通|跑尸距离
祝福搭配与逃离冥界|动作反馈|反复挑战
攀爬冲刺的精确跳跃|关卡设计|连续失败
战斗与对话中的选择|叙事互动|文字节奏
道具叠加的地下室挑战|组合变化|随机惩罚
卡牌构筑与路线选择|策略取舍|关键牌随机
武器词条与横版闯关|战斗节奏|重复死亡
手绘动画与首领战|画面风格|高强度读招
交界地探索与首领挑战|开放探索|难度压力
夜之城任务与义体搭配|角色塑造|开放世界琐事
掷骰检定与回合制战斗|角色扮演|回合等待
荒野骑行与帮派故事|环境细节|操作节奏偏慢
猎魔委托与剧情分支|任务叙事|战斗手感
废土探索与聚落建造|探索收集|整理负重
武器招式与大型怪物狩猎|协作狩猎|反复刷素材
架势攻防与忍杀|攻防节奏|挫败感
精准跳跃与快速重试|关卡节奏|操作门槛
猴子塔组合与路线防守|塔防布局|后期局时长
道路交通与城市规划|模拟经营|堵车管理
殖民者关系与突发事件|涌现故事|随机灾难
传送带规划与工厂自动化|系统设计|产线维护
立体工厂与流水线搭建|空间规划|物流负担
维京探索与基地建设|合作生存|采集耗时
季节生存与伙伴分工|资源管理|饥饿压力
基地防守与资源争夺|多人博弈|离线被抄家
海底探索与载具制造|探索氛围|深海压迫
天际省冒险与角色成长|自由探索|老式战斗
逃生者与杀手的不对称追逐|追逐心理战|匹配体验
船员推理与冒名者伪装|社交推理|依赖语音沟通
僵尸末日与物资搜集|生存模拟|系统学习成本
俯视角突袭与快速重试|动作节奏|高频失败'''.splitlines()


def main():
    rng = random.Random(SEED)
    manifest = [m for m in json.loads((DATA / 'manifest.json').read_text(encoding='utf-8')) if not m.get('demo')]
    connection = connect()
    with connection.cursor() as cursor:
        cursor.execute('SELECT user_id,created_at FROM user ORDER BY user_id')
        users = list(cursor.fetchall())
        cursor.execute('SELECT product_id FROM product ORDER BY product_id')
        old_ids = [r[0] for r in cursor.fetchall()]
        for table, column in [('tag','tag_id'),('language','language_id'),('feature','feature_id')]:
            cursor.execute('SELECT `' + column + '`,name FROM `' + table + '`')
            globals()[table + '_ids'] = {name: i for i, name in cursor.fetchall()}
    connection.close()
    assert all(i < 1000 for i in old_ids), 'Catalog ID range already in use; inspect before rebuilding'
    prior_plan = DATA/'plan.json'
    captured = datetime.fromisoformat(json.loads(prior_plan.read_text(encoding='utf-8'))['generated_at']) if prior_plan.exists() else now().replace(tzinfo=None)
    plan = []
    def add(sql, params=()): plan.append([sql, list(params)])
    def insert(table, values):
        cols = ','.join('`'+k+'`' for k in values)
        add('INSERT INTO `'+table+'` ('+cols+') VALUES ('+','.join(['%s']*len(values))+')', values.values())
    def dictionary(table, name, icon=None):
        ids = globals()[table+'_ids']
        if name not in ids:
            ids[name] = max([1999]+list(ids.values()))+1
            row = {table+'_id':ids[name], 'name':name}
            if icon is not None: row['icon_url'] = icon
            insert(table,row)
        if icon is not None:
            add('UPDATE feature SET icon_url=%s WHERE feature_id=%s',(icon,ids[name]))
        return ids[name]
    add('UPDATE product SET status=\'OFF_SALE\' WHERE product_id IN ('+','.join(map(str,old_ids))+')')
    add('DELETE FROM game_tag WHERE game_product_id IN ('+','.join(map(str,old_ids))+')')
    # Only a small, verified language set is exposed, using official support flags.
    langs = {0:'英语',6:'简体中文',7:'繁体中文',10:'日语',4:'韩语',1:'德语',2:'法语',8:'俄语',3:'意大利语',5:'西班牙语'}
    feature_names = {2:'单人',1:'多人',9:'合作',38:'在线合作',22:'Steam 成就',23:'Steam 云存档',30:'Steam 创意工坊',28:'完全支持控制器',18:'部分支持控制器'}
    features_root = ROOT / 'src/main/resources/static/uploads/features/catalog'
    features_root.mkdir(parents=True,exist_ok=True)
    for key,name in feature_names.items():
        (features_root/f'{key}.svg').write_text(f'<svg xmlns="http://www.w3.org/2000/svg" width="32" height="32" viewBox="0 0 32 32"><rect x="2" y="2" width="28" height="28" rx="4" fill="#223e53"/><text x="16" y="21" font-size="13" text-anchor="middle" fill="#66c0f4">{key}</text></svg>',encoding='utf-8')
    app_to_pid = {m['appid']:m['product_id'] for m in manifest}
    summaries = []
    for n,m in enumerate(manifest):
        x=m['official_item']; pid=m['product_id']; app=m['appid']; base=x.get('best_purchase_option',{})
        if x.get('is_free'): price=Decimal(0)
        else:
            assert base.get('formatted_final_price','').startswith('¥'), f'Not a verified CNY price: {app}'
            price=Decimal(base.get('original_price_in_cents',base['final_price_in_cents']))/100
        discount = Decimal(str([0,.3,.5,.6,0,.75][n%6])) if price else Decimal(0)
        release = datetime.fromtimestamp(x['release']['steam_release_date'],TZ).date()
        suppath=DATA/'sources'/f'{app}-supplement.json'
        profile=(json.loads(suppath.read_text(encoding='utf-8'))['data'].get('profile') or {}) if suppath.exists() else {}
        if m['product_type']=='GAME':
            topic,quality,cost=TOPICS[GAMES.index(app)].split('|')
            description=f'## {x["name"]}\n\n围绕{topic}展开。\n\n### 玩法与体验\n\n可重点体验{quality}，同时需要考虑{cost}是否适合自己的游玩习惯。\n\n### 商品资料\n\n开发商：'+ '、'.join(d['name'] for d in x['basic_info'].get('developers',[]))+'。本页为课程演示整理；价格采集地区为中国区，演示折扣由sDeam自行安排。'
        else:
            description=f'## {x["name"]}\n\n这是本体游戏的附加内容，关联商品ID：{app_to_pid[m["base_appid"]]}。\n\n'+re.sub(r'\[[^\]]*\]','',x.get('full_description_bbcode',''))[:650]+'\n\n仅供课程演示；展示折扣由sDeam安排。'
        insert('product',dict(product_id=pid,name=x['name'],short_description=x['basic_info'].get('short_description','')[:500] or x['name'],detailed_description=description,cover_url=f'/uploads/products/{pid}/cover.jpg',product_type=m['product_type'],status='ON_SALE',discount_rate=discount))
        m['base_price']=str(price);m['demo_discount']=str(discount);m['release_date']=str(release);m['missing']=[]
        if m['product_type']=='GAME':
            pc=(profile.get('sysreq') or {}).get('pc') or {}
            minimum='\n'.join(pc.get('min') or []) or '当前公开来源未提供或无法核实PC最低配置，未编造配置。'
            recommended='\n'.join(pc.get('rec') or []) or '当前公开来源未提供或无法核实PC推荐配置，未编造配置。'
            if not pc.get('min'):m['missing'].append('minimum_requirements')
            if not pc.get('rec'):m['missing'].append('recommended_requirements')
            insert('game',dict(product_id=pid,base_price=price,release_date=release,developer='、'.join(d['name'] for d in x['basic_info'].get('developers',[])) or '公开来源未提供',publisher='、'.join(d['name'] for d in x['basic_info'].get('publishers',[])) or '公开来源未提供',minimum_requirements=minimum,recommended_requirements=recommended))
            fallback_tags={400:['解谜','第一人称','平台解谜'],72850:['开放世界','角色扮演','奇幻'],219150:['俯视射击','动作','像素图形']}
            tags=(profile.get('tags') or fallback_tags.get(app,[]))[:10]
            m['tag_source']='haha1.cn cached Steam tags' if profile.get('tags') else '手工依据官方简介及玩法主题整理'
            aliases={'类魂系列':'类魂','在线合作':'多人合作','合作':'多人合作','平台游戏':'平台跳跃','基地建造':'基地建设'}
            for tag in dict.fromkeys(aliases.get(tag,tag) for tag in tags):
                insert('game_tag',dict(game_product_id=pid,tag_id=dictionary('tag',tag)))
            for image in m['images'][1:]:
                insert('game_screenshot',dict(game_product_id=pid,image_url=image['http_path'],sort_order=int(image['http_path'].split('/')[-1].split('.')[0])))
            for lang in x.get('supported_languages',[]):
                if lang.get('supported') and lang.get('elanguage') in langs:
                    insert('game_language',dict(game_product_id=pid,language_id=dictionary('language',langs[lang['elanguage']]),interface_supported=1,audio_supported=int(lang.get('full_audio',False)),subtitle_supported=int(lang.get('subtitles',False))))
            categories={v for group in x.get('categories',{}).values() for v in group}
            for f in categories & feature_names.keys():
                fid=dictionary('feature',feature_names[f],f'/uploads/features/catalog/{f}.svg')
                insert('game_feature',dict(game_product_id=pid,feature_id=fid))
        else:
            assert x['type']==4 and x['related_items']['parent_appid']==m['base_appid']
            insert('dlc',dict(product_id=pid,game_product_id=app_to_pid[m['base_appid']],base_price=price))
    for i,components in enumerate([[1091500,2138330],[1245620,2778580],[294100,1149640,1392840],[582010,1118010]]):
        pid=1046+i; source=app_to_pid[components[0]]
        presentation=json.loads((DATA/'bundle-presentation.json').read_text(encoding='utf-8'))[str(pid)]
        dest=ROOT/f'src/main/resources/static/uploads/products/{pid}/cover.jpg';dest.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(ROOT/f'src/main/resources/static/uploads/products/{source}/cover.jpg',dest)
        insert('product',dict(product_id=pid,name=presentation['name'],short_description=presentation['short_description'],detailed_description=presentation['detailed_description'],cover_url=f'/uploads/products/{pid}/cover.jpg',product_type='BUNDLE',status='ON_SALE',discount_rate=Decimal('.3')))
        insert('bundle',dict(product_id=pid))
        for a in components:insert('bundle_component',dict(bundle_product_id=pid,component_product_id=app_to_pid[a]))
        manifest.append({'product_id':pid,'name':presentation['name'],'product_type':'BUNDLE','demo':True,'components':components,'cover_source_product_id':source})
    add('DELETE FROM tag WHERE NOT EXISTS (SELECT 1 FROM game_tag WHERE game_tag.tag_id=tag.tag_id)')
    # Reuse 20 existing users; add only enough users for the largest sample (80).
    sample_counts=[80,12,28,65,75,60,35,72,70,68,58,24,30,18,42,39,33,78,70,76,65,60,40,45,55,8,15,20,25,16,12,18,24,22,10,0,7,9,14,0]
    max_count=max(sample_counts)
    userfile=DATA/'simulated-users.json'
    if userfile.exists(): new_users=json.loads(userfile.read_text(encoding='utf-8'))
    else:
        new_users=[dict(user_id=max(u[0] for u in users)+i+1,username=f'course_demo_{i+1:03}',email=f'course_demo_{i+1:03}@example.test',password_hash='{bcrypt}'+bcrypt.hashpw(b'SdeamTest!2026',bcrypt.gensalt(rounds=12)).decode(),created_at='2025-01-01 09:00:00') for i in range(max(0,max_count-len(users)))]
        save_json(userfile,new_users)
    for row in new_users:
        insert('user',dict(row, nickname=row.get('nickname', row['username'])));users.append((row['user_id'],datetime.fromisoformat(row['created_at'])))
    reviews=[]
    prefixes=['','这次体验里，','按我的习惯，','仔细玩下来，','个人感受是：','值得说说的是，','对我而言，','这一点很明确：']
    for n,m in enumerate(manifest):
        total=sample_counts[n] if n<40 else [26,18,10,8,22,7,12,9,6,8][n-40]
        rate=[.98,.95,.9,.92,.82,.62,.85,.97,.96,.94,.93,.9,.95,.87,.95,.89,.9,.91,.86,.96,.93,.9,.8,.88,.94,.8,.9,.84,.92,.95,.88,.86,.83,.69,.91,.9,.63,.78,.81,.9][n] if n<40 else ([.88,.76,.84,.72,.86,.29,.9,.8,.79,.88][n-40])
        positive=round(total*rate)
        chosen=rng.sample(users,total)
        if n<40:topic,quality,cost=TOPICS[n].split('|')
        else:topic=m['name'];quality='附加内容的玩法扩展' if n<46 else '固定组合的内容搭配';cost='对本体的依赖和额外预算' if n<46 else '组合内部分内容对我缺乏吸引力'
        good=[f'{topic}是吸引我继续玩的部分',f'{quality}对我很有吸引力',f'我愿意为{topic}再花些时间',f'{quality}符合我的期待']
        bad=[f'{cost}让我难以投入',f'我对{topic}没有产生预期的兴趣',f'{quality}并没有说服我继续玩',f'如果在意{cost}，建议先慎重考虑']
        pools={1:[p+'。'.join(seq)+'。' for p in prefixes for k in [1,2,3] for seq in itertools.permutations(good,k)],0:[p+'。'.join(seq)+'。' for p in prefixes for k in [1,2,3] for seq in itertools.permutations(bad,k)]}
        for pool in pools.values():rng.shuffle(pool)
        release=datetime.fromisoformat(m.get('release_date','2025-01-01'))
        for j,(uid,registered) in enumerate(chosen):
            recommended=int(j<positive); earliest=max(registered+timedelta(days=1),release)
            assert earliest<captured
            created=earliest+timedelta(seconds=rng.randrange(max(1,int((captured-earliest).total_seconds()))))
            row=dict(user_id=uid,product_id=m['product_id'],recommended=recommended,content='【课程模拟评价】'+pools[recommended].pop(),created_at=created,updated_at=created)
            insert('review',row);reviews.append(row)
        summaries.append({'product_id':m['product_id'],'name':m['name'],'review_count':total,'positive_count':positive,'positive_rate':round(positive/total*100,2) if total else None})
    add('DELETE FROM featured_product WHERE product_id IN ('+','.join(map(str,old_ids))+')')
    add("SET @catalog_today=DATE(CONVERT_TZ(UTC_TIMESTAMP(),'+00:00','+08:00'))")
    # Only new product recommendations are inserted; never overwrite existing positions.
    for day in range(7):
        for position,pid in enumerate([1000,1007,1017,1018,1040,1046],1):
            add('INSERT INTO featured_product(product_id,featured_date,sort_order) SELECT %s,DATE_ADD(@catalog_today,INTERVAL %s DAY),%s WHERE NOT EXISTS (SELECT 1 FROM featured_product WHERE featured_date=DATE_ADD(@catalog_today,INTERVAL %s DAY) AND (product_id=%s OR sort_order=%s))',(pid,day,position,day,pid,position))
    save_json(DATA/'manifest.json',manifest)
    save_json(DATA/'plan.json',{'generated_at':captured,'seed':SEED,'old_product_ids':old_ids,'new_users':len(new_users),'reviews':summaries,'statements':plan})
    def escape(v):
        if isinstance(v,Decimal):return str(v)
        return pymysql.converters.escape_item(v,'utf8mb4')
    sql='-- Course catalog. Preserve historical products/transactions; review ownership exception approved.\nSET NAMES utf8mb4;\nSET SESSION time_zone=\'+08:00\';\nSTART TRANSACTION;\n'
    for stmt,params in plan:
        for v in params:stmt=stmt.replace('%s',escape(v),1)
        sql+=stmt+';\n'
    (DATA/'catalog.sql').write_text(sql+'COMMIT;\n',encoding='utf-8')
    print('Prepared products/users/reviews:',len(manifest),len(new_users),sum(r['review_count'] for r in summaries))


if __name__=='__main__':main()
