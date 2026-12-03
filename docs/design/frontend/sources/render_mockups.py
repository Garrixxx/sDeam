"""Reproducible static design boards, not frontend or business logic.
Python 3 + Pillow; writes paired PNG and editable SVG with embedded artwork.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageOps, ImageFilter
import base64, html, json
import re

ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'references'/'assets'; OUT=ROOT/'mockups'
OUT.mkdir(exist_ok=True)
FONT='C:/Windows/Fonts/msyh.ttc'
BOLD='C:/Windows/Fonts/msyhbd.ttc'
WHITE='#ffffff'; TEXT='#c7d5e0'; MUTED='#8f98a0'; BLUE='#66c0f4'
GAMES=[('cyberpunk','赛博朋克 2077',298,149,50,'2020-12-10'),('elden','艾尔登法环',298,208.60,30,'2022-02-25'),('rdr','Red Dead Redemption 2',279,69.75,75,'2019-12-06'),('hades','Hades',92,46,50,'2020-09-17'),('hollow','Hollow Knight',48,24,50,'2017-02-25'),('baldur','Baldur’s Gate 3',298,238.40,20,'2023-08-03'),('phantom','赛博朋克 2077：往日之影',149,119.20,20,'')]

class Board:
    def __init__(self,h):
        self.im=Image.new('RGB',(1440,h),'#1b2838'); self.d=ImageDraw.Draw(self.im)
        self.svg=[f'<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="1440" height="{h}" viewBox="0 0 1440 {h}">', '<rect width="1440" height="100%" fill="#1b2838"/>']; self.h=h
        self.gradient(0,104,1440,min(h-104,650),'#243e53','#1b2838')
    def rect(self,x,y,w,h,c,stroke=None):
        self.d.rectangle((x,y,x+w-1,y+h-1),fill=c,outline=stroke)
        self.svg.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{c}" stroke="{stroke or "none"}"/>')
    def gradient(self,x,y,w,h,c1,c2):
        import PIL.ImageColor as C
        a=C.getrgb(c1); b=C.getrgb(c2)
        for i in range(h):
            c=tuple(round(a[j]+(b[j]-a[j])*i/max(1,h-1)) for j in range(3)); self.d.line((x,y+i,x+w-1,y+i),fill=c)
        ident=f'g{len(self.svg)}'; self.svg.append(f'<defs><linearGradient id="{ident}" x2="0" y2="1"><stop stop-color="{c1}"/><stop offset="1" stop-color="{c2}"/></linearGradient></defs><rect x="{x}" y="{y}" width="{w}" height="{h}" fill="url(#{ident})"/>')
    def text(self,x,y,s,size=14,c=TEXT,bold=False,maxw=None):
        s=s.replace('⊞','')
        f=ImageFont.truetype(BOLD if bold else FONT,size)
        if maxw:
            while self.d.textlength(s,font=f)>maxw: s=s[:-2]+'…'
        if any(ch in s for ch in '▾⌕✓'):
            xx=x
            for part in re.split('([▾⌕✓])',s):
                if part=='▾':
                    pts=[(xx,y+size*.4),(xx+8,y+size*.4),(xx+4,y+size*.75)]
                    self.d.polygon(pts,fill=c);self.svg.append(f'<polygon points="'+ ' '.join(f'{a},{b}' for a,b in pts)+f'" fill="{c}"/>');xx+=10
                elif part=='✓':
                    pts=[(xx,y+size*.5),(xx+4,y+size*.8),(xx+10,y+size*.15)]
                    self.d.line(pts,fill=c,width=2);self.svg.append(f'<polyline points="'+ ' '.join(f'{a},{b}' for a,b in pts)+f'" fill="none" stroke="{c}" stroke-width="2"/>');xx+=13
                elif part=='⌕':
                    self.d.ellipse((xx,y+1,xx+8,y+9),outline=c,width=2);self.d.line((xx+7,y+8,xx+12,y+13),fill=c,width=2)
                    self.svg.append(f'<circle cx="{xx+4}" cy="{y+5}" r="4" fill="none" stroke="{c}"/><path d="M{xx+7},{y+8}l5,5" stroke="{c}"/>');xx+=14
                else:
                    self.text(xx,y,part,size,c,bold);xx+=self.d.textlength(part,font=f)
            return
        self.d.text((x,y),s,font=f,fill=c,anchor='lt')
        self.svg.append(f'<text x="{x}" y="{y}" dominant-baseline="text-before-edge" font-family="Microsoft YaHei,Arial,sans-serif" font-size="{size}" font-weight="{700 if bold else 400}" fill="{c}">{html.escape(s)}</text>')
    def para(self,x,y,s,width,size=14,c=TEXT,line=23):
        f=ImageFont.truetype(FONT,size); row=''
        for char in s:
            if char=='\n' or self.d.textlength(row+char,font=f)>width:
                self.text(x,y,row,size,c); y+=line; row='' if char=='\n' else char
            else: row+=char
        if row:self.text(x,y,row,size,c)
        return y+line
    def image(self,key,x,y,w,h,file=None,dim=False):
        p=A/(file or (key+'-header.jpg'))
        im=ImageOps.fit(Image.open(p).convert('RGB'),(w,h),method=Image.Resampling.LANCZOS)
        if dim: im=Image.blend(ImageOps.grayscale(im).convert('RGB'),Image.new('RGB',im.size,'#16202d'),.82)
        self.im.paste(im,(x,y))
        import io
        buf=io.BytesIO(); im.save(buf,format='JPEG',quality=92)
        encoded=base64.b64encode(buf.getvalue()).decode()
        self.svg.append(f'<image x="{x}" y="{y}" width="{w}" height="{h}" xlink:href="data:image/jpeg;base64,{encoded}"/>')
    def button(self,x,y,w,label,kind='blue',h=32):
        colors={'blue':('#294c64','#234057',BLUE),'green':('#8caf13','#536f0c','#d2e885'),'login':('#27a4f2','#1764d0',WHITE),'disabled':('#34404a','#34404a','#75808a')}
        a,b,c=colors[kind]; self.gradient(x,y,w,h,a,b)
        f=ImageFont.truetype(FONT,14); tw=self.d.textlength(label,font=f)
        self.text(x+(w-tw)//2,y+(h-14)//2,label,14,c)
    def input(self,x,y,w,label,h=32):
        self.rect(x,y,w,h,'#101b26','#0c1721');self.text(x+10,y+8,label,13,MUTED)
    def tags(self,x,y,labels):
        for s in labels:
            w=int(self.d.textlength(s,font=ImageFont.truetype(FONT,12)))+14
            self.rect(x,y,w,21,'#264456');self.text(x+7,y+4,s,12,BLUE);x+=w+4
    def price(self,x,y,g,buy=False):
        _,_,old,new,off,_=g
        if off:
            self.rect(x,y,63,40,'#4c6b22');self.text(x+5,y+7,f'-{off}%',23,'#beee11')
            self.rect(x+63,y,87,40,'#16202d');self.text(x+72,y+3,f'¥ {old:.2f}',11,'#738895')
            self.d.line((x+72,y+10,x+128,y+10),fill='#738895');self.svg.append(f'<path d="M{x+72} {y+10}h56" stroke="#738895"/>')
            self.text(x+72,y+19,f'¥ {new:.2f}',14,'#beee11')
        else:
            self.rect(x,y,150,40,'#16202d');self.text(x+55,y+12,f'¥ {new:.2f}',14,WHITE)
        if buy:self.button(x+154,y,132,'添加至购物车','green',40)
    def header(self,active='商店',signed=False,store=True):
        self.rect(0,0,1440,104,'#171d25')
        self.d.ellipse((254,33,282,61),outline=TEXT,width=3)
        self.svg.append('<circle cx="268" cy="47" r="14" fill="none" stroke="#c7d5e0" stroke-width="3"/>')
        self.text(296,32,'sDeam',32,TEXT,bold=True)
        for x,t in [(470,'商店'),(532,'游戏库'),(612,'账户')]:
            self.text(x,43,t,16,BLUE if t==active else '#dcdedf')
            if t==active:self.rect(x,65,48 if t!='游戏库' else 60,3,'#1a9fff')
        self.text(1040,12,'demo_user  ▾' if signed else '登录  |  简体中文 ▾',11,'#b8b6b4')
        if store:
            self.gradient(250,136,940,36,'#427fa8','#21577b')
            for x,t in [(264,'您的商店  ▾'),(392,'新品与热门  ▾'),(546,'类别  ▾'),(650,'特惠')]:self.text(x,146,t,13,WHITE)
            self.input(948,140,236,'搜索商店     ⌕',28)
            if signed:self.rect(1090,114,100,20,'#577b91');self.text(1100,117,'购物车（2）',11,WHITE)
    def section(self,x,y,title,w=940,more=False):
        self.text(x,y,title,17,WHITE);self.rect(x,y+28,w,1,'#365269')
        if more:self.button(x+w-88,y-4,88,'浏览全部',h=28)
    def footer(self,y):
        self.rect(0,y,1440,self.h-y,'#171d25');self.rect(250,y+24,940,1,'#39424e')
        self.text(250,y+42,'sDeam',23,TEXT,bold=True)
        self.text(380,y+42,'Java + 数据库课程项目 · 非 Steam 官方网站',12,MUTED)
        self.text(380,y+65,'游戏宣传素材仅作设计参考；价格、评测与账户均为演示数据。',11,MUTED)
    def save(self,name):
        self.im.save(OUT/(name+'.png'));(OUT/(name+'.svg')).write_text('\n'.join(self.svg+['</svg>']),encoding='utf-8')

def row(b,g,x,y,w=686,h=72,library=False):
    b.rect(x,y,w,h,'#162531');b.image(g[0],x,y+(h-min(h,64))//2,120 if h==56 else 136,min(h,64))
    b.text(x+148,y+12,g[1],15,TEXT,maxw=w-330)
    b.text(x+148,y+39,('已拥有 · 游戏附加内容' if g[0]=='phantom' else '已拥有 · 游戏') if library else ('DLC' if g[0]=='phantom' else '游戏')+'   |   '+g[5],11,MUTED)
    if library:b.button(x+w-112,y+20,100,'查看商店页')
    else:b.text(x+w-238,y+14,'好评率 92%',11,BLUE);b.price(x+w-158,y+(8 if h==56 else 16),g)

def home():
    b=Board(1660);b.header();b.section(250,211,'精选和推荐')
    b.text(62,258,'浏览分类',13,BLUE)
    for i,t in enumerate(['所有商品','新品','特惠','游戏','DLC','捆绑包']):b.text(62,290+i*27,t,12,MUTED)
    b.text(62,490,'按标签浏览',13,BLUE)
    for i,t in enumerate(['动作','角色扮演','冒险','独立','开放世界']):b.text(62,522+i*27,t,12,MUTED)
    b.image('cyberpunk',250,252,616,353,file='cyberpunk-hero.jpg')
    b.rect(866,252,324,353,'#101b27');b.text(883,272,'赛博朋克 2077',25,WHITE)
    b.image('cyberpunk',883,320,290,136)
    b.text(883,477,'现已推出',20,WHITE);b.tags(883,514,['开放世界','角色扮演','科幻'])
    b.price(883,550,GAMES[0]);b.text(1160,567,'⊞',18,MUTED)
    b.button(218,397,28,'‹',h=68);b.button(1194,397,28,'›',h=68)
    for i in range(9):b.rect(606+i*24,621,16,8,'#c7d5e0' if i==0 else '#496478')
    b.section(250,670,'特别优惠',more=True)
    for i,g in enumerate([GAMES[1],GAMES[2]]):
        x=250+i*318;b.image(g[0],x,711,304,143);b.gradient(x,854,304,104,'#245879','#16394e')
        b.text(x+12,865,g[1],16,WHITE);b.text(x+12,889,'特别促销 · 演示优惠',11,BLUE);b.price(x+142,909,g)
    for i,g in enumerate([GAMES[3],GAMES[4]]):
        y=711+i*127;b.image(g[0],886,y,304,78);b.rect(886,y+78,304,42,'#83b5cc');b.price(1038,y+79,g)
    b.section(250,1001,'按标签浏览')
    for i,t in enumerate(['动作','角色扮演','冒险','独立']):
        x=250+i*239;b.gradient(x,1043,223,58,'#396c8d','#26485f');b.text(x+80,1061,t,18,WHITE)
    for x,t in [(250,'热门商品'),(350,'新品'),(414,'优惠')]:b.text(x,1140,t,15,WHITE if x==250 else MUTED)
    b.rect(250,1167,940,2,'#66c0f4')
    for i,g in enumerate(GAMES[4:7]):row(b,g,250,1181+i*80,940)
    b.footer(1510);b.save('store-home')

def search():
    b=Board(1060);b.header();b.text(250,204,'所有产品',28,WHITE)
    b.rect(250,253,686,55,'#223b50');b.input(262,264,408,'输入搜索词或标签');b.button(678,264,72,'搜索');b.text(764,273,'排序：相关性 ▾',12,TEXT)
    b.text(250,327,'7 个匹配的搜索结果',13,TEXT);b.text(741,328,'清除全部筛选',12,BLUE)
    for i,g in enumerate(GAMES):row(b,g,250,356+i*62,h=56)
    b.text(250,847,'显示第 1–7 项，共 7 项',12,MUTED);b.button(844,837,34,'1');b.text(892,846,'›',16,MUTED)
    sections=[('价格', ['所有价格','仅显示特惠']),('商品类型',['游戏','DLC','捆绑包']),('按标签缩小范围',['动作','开放世界','角色扮演','冒险','独立'])]
    yy=253
    for title,items in sections:
        b.rect(950,yy,240,33,'#29465c');b.text(962,yy+8,title,14,WHITE);yy+=33
        b.rect(950,yy,240,len(items)*33+12,'#182938')
        for i,t in enumerate(items):b.rect(964,yy+12+i*33,15,15,'#344c60');b.text(988,yy+12+i*33,t,13,TEXT)
        yy+=len(items)*33+26
    b.footer(930);b.save('search-results')

def detail():
    b=Board(1810);b.header();b.text(250,202,'所有游戏  >  角色扮演  >  赛博朋克 2077',12,MUTED)
    b.text(250,231,'赛博朋克 2077',28,WHITE)
    b.image('cyberpunk',250,280,616,347,file='cyberpunk-hero.jpg')
    for i,fn in enumerate(['cyberpunk-hero.jpg','cyberpunk-header.jpg','cyberpunk-hero.jpg','cyberpunk-hero.jpg','cyberpunk-header.jpg']):
        b.image('cyberpunk',250+i*124,635,116,65,file=fn)
    b.rect(250,703,116,3,BLUE)
    b.image('cyberpunk',882,280,308,144)
    b.para(882,438,'在夜之城扮演雇佣兵，探索开放世界，书写属于自己的故事。',308,13,line=21)
    for i,(label,value) in enumerate([('全部评测：','好评率 92%（1,248）'),('发行日期：','2020 年 12 月 10 日'),('开发商：','CD PROJEKT RED'),('发行商：','CD PROJEKT RED')]):
        b.text(882,522+i*27,label,11,MUTED);b.text(958,522+i*27,value,12,BLUE if i!=1 else TEXT)
    b.text(882,646,'该产品的热门标签：',11,MUTED);b.tags(882,667,['赛博朋克','开放世界','角色扮演'])
    b.rect(250,734,940,43,'#142230');b.text(266,748,'所有截图与价格均用于设计演示',12,MUTED)
    b.gradient(250,804,616,100,'#344657','#283749');b.text(266,821,'购买 赛博朋克 2077',22,WHITE);b.text(266,854,'游戏本体',12,TEXT);b.price(564,880,GAMES[0],True)
    b.gradient(250,949,616,126,'#344657','#283749');b.text(266,966,'购买 赛博朋克 2077：组合包',21,WHITE);b.text(266,1004,'包含 2 件：游戏本体、往日之影 DLC',13,TEXT);b.text(266,1030,'查看捆绑包内容',12,BLUE)
    bundle=('cyberpunk','组合包',447,357.60,20,'');b.price(564,1052,bundle,True)
    b.section(250,1130,'此游戏的附加内容',616)
    row(b,GAMES[6],250,1170,616)
    b.section(250,1282,'关于这款游戏',616)
    b.para(250,1325,'扮演身怀绝技的雇佣兵，穿梭于繁华与危险并存的城市。选择任务、探索街区，塑造自己的旅程。此处为设计演示文案，正式内容由商品详细介绍提供。',616,14,line=24)
    b.section(250,1434,'系统需求',616);b.text(250,1481,'最低配置',14,WHITE);b.text(566,1481,'推荐配置',14,WHITE)
    b.para(250,1512,'操作系统：Windows 10 64 位\n处理器、内存及显卡：以商品文本为准',286,12,line=23)
    b.para(566,1512,'操作系统：Windows 10 64 位\n配置由后端提供的完整文本展示',300,12,line=23)
    b.rect(882,804,308,98,'#152330');b.text(896,820,'游戏功能',14,WHITE);b.tags(896,856,['单人','成就','云存档'])
    b.rect(882,923,308,158,'#152330');b.text(896,939,'语言支持',14,WHITE)
    for i,t in enumerate(['语言          界面    配音    字幕','简体中文      ✓       ✓       ✓','英语             ✓       ✓       ✓']):b.text(896,975+i*28,t,12,TEXT)
    b.rect(882,1110,308,122,'#152330');b.text(896,1126,'用户评测',14,WHITE);b.text(896,1157,'92% 的玩家推荐此商品',17,BLUE);b.text(896,1194,'共 1,248 条 · 演示数据',12,MUTED)
    b.footer(1670);b.save('game-detail')

def cart():
    b=Board(1050);b.header(signed=True);b.text(250,206,'商店  >  您的购物车',12,MUTED);b.text(250,239,'您的购物车',30,WHITE)
    for i,g in enumerate([GAMES[0],GAMES[4]]):
        y=300+i*178;b.rect(250,y,616,158,'#16202d');b.image(g[0],266,y+16,200,94);b.text(482,y+19,g[1],18,WHITE);b.price(700,y+49,g)
        b.button(482,y+107,180,'为自己购买  ▾');b.text(793,y+119,'移除',12,MUTED)
    b.button(250,682,124,'继续购物');b.text(775,694,'移除所有',12,MUTED)
    b.rect(882,300,308,308,'#16202d');b.text(902,323,'预计总额',16,WHITE);b.text(1072,323,'¥ 173.00',18,WHITE)
    b.rect(902,363,268,1,'#344250');b.para(902,385,'选择购买方式后继续结算。订单金额以结算结果为准。',268,13,line=23)
    b.button(902,466,268,'继续结算','green',40);b.para(902,532,'课程项目演示，不发生真实扣款。',268,12,MUTED,line=21)
    b.section(250,768,'购买说明',940);b.para(250,815,'支持为自己购买或选择礼物购买方式。赠送对象选择、持有冲突、支付流程与限制将在业务规则确认后细化。',616,13,MUTED,line=24)
    b.footer(920);b.save('shopping-cart')

def login():
    b=Board(1000);b.header(store=False)
    b.image('cyberpunk',0,104,1440,715,file='cyberpunk-hero.jpg',dim=True)
    b.text(410,213,'登录',32,WHITE)
    b.rect(410,278,620,374,'#181a21');b.text(446,313,'使用 sDeam 账户名称登录',14,'#1999ff')
    b.input(446,344,548,'demo_user',43);b.text(446,412,'密码',13,'#afafaf');b.input(446,441,548,'••••••••',43)
    b.button(585,519,270,'登录','login',48);b.text(446,607,'课程演示账户 · 非 Steam 账号',12,MUTED)
    b.text(474,711,'sDeam 游戏商店',22,WHITE);b.text(474,751,'浏览游戏、管理购物车，查看已拥有的游戏。',14,TEXT)
    b.footer(854);b.save('login')

def library():
    b=Board(1170);b.header(active='游戏库',signed=True,store=False)
    b.text(250,146,'您的游戏库',28,WHITE);b.text(250,188,'6 款游戏 · 1 项附加内容',12,MUTED)
    b.rect(250,233,220,725,'#17212e');b.input(262,249,196,'按名称搜索游戏',34)
    b.text(266,310,'全部（7）',14,BLUE);b.text(266,347,'游戏（6）',13,TEXT);b.text(266,383,'附加内容（1）',13,TEXT);b.rect(262,419,196,1,'#34404c')
    for i,g in enumerate([*GAMES[:6],GAMES[6]]):
        y=439+i*50
        if i==0:b.rect(250,y-7,220,44,'#314b62')
        b.text(266,y,g[1],12,WHITE if i==0 else TEXT,maxw=184)
    b.text(490,239,'全部收藏',18,WHITE);b.button(1020,230,170,'排序：获得时间 ▾')
    gs=[*GAMES[:6]]
    for i,g in enumerate(gs):
        x=490+(i%3)*238;y=286+(i//3)*211
        b.image(g[0],x,y,224,105);b.rect(x,y+105,224,85,'#203246');b.text(x+12,y+117,g[1],14,WHITE,maxw=200)
        b.text(x+12,y+146,'已拥有',12,'#a4d007');b.text(x+12,y+168,'查看商店页  ›',12,BLUE)
    b.section(490,743,'附加内容',700);row(b,GAMES[6],490,787,700,83,True)
    b.text(490,898,'只展示所有权；捆绑包按组成商品分别入库。',12,MUTED)
    b.footer(1020);b.save('game-library')

def states():
    b=Board(980);b.text(90,44,'sDeam / 组件状态与商品变体',25,WHITE);b.text(90,85,'设计审查附图 · 非业务规则定稿',12,MUTED)
    b.text(90,139,'导航下拉',18,WHITE);b.rect(90,179,210,126,'#263d50')
    for i,t in enumerate(['您的商店','浏览全部商品','按标签浏览']):b.text(106,195+i*34,t,14,WHITE)
    b.text(365,139,'按钮状态',18,WHITE)
    for i,(label,kind) in enumerate([('默认','blue'),('悬停示意','login'),('暂不可用','disabled')]):b.button(365+i*150,183,132,label,kind,36)
    b.text(365,248,'键盘焦点：外侧 2px #66c0f4；禁用不响应操作',13,TEXT)
    b.section(90,350,'DLC：继承公共详情；增加所属本体提示',1260)
    b.rect(90,394,616,74,'#294352');b.text(106,409,'附加内容：往日之影',20,WHITE);b.text(106,441,'所属游戏：赛博朋克 2077   查看游戏本体 ›',13,BLUE)
    b.gradient(90,488,616,96,'#344657','#283749');b.text(106,505,'购买 往日之影',21,WHITE);b.price(404,557,GAMES[6],True)
    b.text(760,409,'不复制本体的发行日期与开发商字段',15,TEXT);b.text(760,446,'DLC 持有与购买校验规则仍待确认',13,MUTED)
    b.section(90,654,'Bundle：固定组成清单；只展示捆绑包自身折扣',1260)
    row(b,GAMES[0],90,700,616);row(b,GAMES[6],90,780,616)
    b.text(760,712,'组成基础价合计：¥ 447.00',17,TEXT);b.text(760,752,'捆绑包优惠：20% → ¥ 357.60',20,'#beee11');b.text(760,794,'不叠加组成商品折扣；不按已拥有内容动态补差',13,MUTED)
    b.text(90,919,'仅用于设计演示；DLC 门槛、赠送与结算限制见待确认事项。',12,MUTED);b.save('component-states')

if __name__=='__main__':
    for fn in [home,search,detail,cart,login,library,states]:fn()
    print('Rendered 7 PNG + 7 SVG design boards')
