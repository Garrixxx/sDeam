# sDeam 游戏商店前端

Vue 3 + Vite + JavaScript + Vue Router + Fetch。首页、搜索和Game/DLC/Bundle详情连接真实接口；没有Mock回退。

## 启动

需要Node.js 20.19+或22.12+、Java 17+、MySQL 8。使用已经迁移的本地sdeam库，不执行reset或任何初始化SQL。数据库连接设置在后端application.yaml。

1. 在IDE运行`com.example.sdeam.SDeamApplication`，程序参数填写`--server.port=18080`。也可在已有Maven环境使用`mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=18080"`；后者需要插件依赖完整，本轮验收使用编译类和缓存依赖直接Java启动。
2. PowerShell进入frontend后执行：

```powershell
npm.cmd ci
$env:API_PROXY_TARGET='http://localhost:18080'
npm.cmd run dev -- --port 5173
```

打开[本地商店](http://127.0.0.1:5173/)。后端若在默认8080运行，可省略环境变量；配置示例见.env.example。Vite将/api和/uploads代理到同一后端，图片来自src/main/resources/static/uploads。静态部署需给这两个路径配置同源反向代理，Vite preview不提供生产代理。

## 验证

```powershell
npm.cmd run build
npm.cmd test
node tests/acceptance.mjs
```

浏览器脚本需要本机Chrome及正在运行的5173前端和18080后端；可以通过STORE_URL改变前端地址。正常流程使用真实数据，只有故障及安全边界使用请求拦截，截图保存到docs/acceptance/store。重跑会更新该目录的验收材料。

只读HTTP脚本为项目根目录的`python scripts/verify_store_http.py`，需要requests/pymysql；数据库保护比较使用本次运行前后的只读snapshot，历史快照仅保留作历史验收证据。

## 范围与限制

搜索URL保存keyword、minPrice、maxPrice、tagIds、sort、page及pageSize，刷新和返回可恢复；后端完成筛选排序分页。详情Markdown经DOMPurify清理，语言只显示名称，在售商品可从详情加入购物车，在购物车内选择自购或赠送并整车结算。图片失败显示占位，接口失败保留重试，不伪造结果。

已有18款游戏存在配置资料缺失，前端如实展示说明。人工推荐排期需后续维护。完整接口结果、浏览器流程、实际截图和后端局部修复说明见[验收材料](../docs/acceptance/store/README.md)。

## 交易模块

商店导航提供购物车、游戏库与订单入口。赠送好友时先在购物车选择礼物选项；确认订单后可模拟支付。接收者从消息进入礼物页领取或拒收，普通退款入口位于游戏库详情。后端数据库需要完成 005 迁移。[交易验收与复现](../docs/acceptance/transaction/README.md)

## 用户、社交与评论联调

本轮新增路由及认证说明见[前端技术](../docs/design/frontend/technical-design.md)，精确后端契约见[用户](../docs/design/user-module.md)与[评论](../docs/design/review/README.md)。继续使用API_PROXY_TARGET及同源/api代理；不要混用localhost与127.0.0.1。

一键真实验收（仓库根目录）：python scripts/frontend/verify.py。需本地MySQL创建临时库权限、pymysql、Java17+、已缓存Maven、Chrome，以及先在frontend运行npm ci。默认独立端口18083/5176，占用则拒绝启动；可用--backend-port/--frontend-port指定。新Worktree未包含被忽略的媒体时，使用--media-root指定主工作区src/main/resources/static，仅读取资源。脚本先分库运行用户/商品及评论测试，再只读复制sdeam到随机UI测试库，使用两个新账户和真实约束下的Library夹具完成Chrome验证。finally停止自身进程并删除自建数据库，核对共享库指纹；不使用reset.sql。

详细测试结果、截图与尚未验证范围见[本轮验收](../docs/acceptance/frontend-user-review/README.md)。不能直接在共享库运行fixture.py；它要求本轮target/frontend-integration/database.json中的随机测试库。
