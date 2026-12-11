# 真实目录与课程模拟评价工具

本目录仅维护数据与资源，不改业务接口。依赖现有Python环境的pymysql、requests、Pillow、bcrypt。所有命令从项目根目录运行。

1. `python scripts/catalog/inspect_database.py`：只读盘点并备份全部本地sdeam。备份位于被Git忽略的target/catalog-work，含账号哈希及历史业务数据，不提交。恢复时须由操作者选择独立空数据库。
2. `python scripts/catalog/collect.py`：读取官方IStoreBrowseService、缓存公开配置补充，并下载官方媒体。可重复运行续传；不会写数据库。官方商店详情API网络不可用时改用另一公开官方接口，没有绕过403或地区限制。仅收集success=1且visible的条目。来源原文与时间在sql/catalog/sources。
3. `python scripts/catalog/build.py`：生成固定种子20261209的plan.json、catalog.sql、评价分布和必要模拟用户。消费官方CN价格；打折时取原价，未打折时取实际售价作为基础价；不把其他区币种当人民币。折扣由sDeam明确设置，不声称是实时Steam优惠。
4. `python scripts/catalog/deploy.py`：在随机命名的独立库恢复历史快照并验证迁移，然后删除该临时库。校验50件在售商品、200张截图引用、评价统计/日期及全部外键。
5. `python scripts/catalog/deploy.py --apply-local`：先完成同样临时库验证，再检查本地数据指纹与备份一致，以单一事务应用并保护交易数据及历史User/Review行；不一致时停止。不要并发编辑数据库。

既有库使用第5步。新建库使用schema.sql、data.sql建立原课程基础数据后，再运行本目录生成的catalog.sql；历史商品保留但下架，正式目录为新ID1000～1049。catalog.sql是一次性事务迁移，重复执行会因主键等约束失败，应停止并ROLLBACK，不忽略错误或逐句强行继续。工具部署会自动回滚异常；备份只用于恢复，不用reset。

迁移保留旧商品名称、详情及ID，只改为下架；旧评测、购物车、游戏库、交易引用不变。旧GameTag和无人引用的旧Tag属于获准整理范围。只删除指向旧模拟商品的推荐排期，新的课程目录安排北京时间当天起7天人工精选；不使用算法。

4个组合为sDeam自行编排，非Steam官方包；封面使用组成游戏的官方封面，不伪装官方组合图。所有媒体仅限本地课程展示，原游戏图像版权归对应权利人；可访问、可下载不意味着获得商业再分发许可。不要将这些图片包当开放许可素材发布。

公开配置补充来源为[haha1.cn蒸汽榜](https://haha1.cn/api)，遵循至少1小时缓存；其价格是最后核对快照，本工具以官方CN价格为价格主来源。无法取得的最低/推荐配置明确写缺失说明；不凭空填硬件。语言的界面/配音/字幕旗标来自官方supported_languages，只选择本项目明确命名的语言；未映射语言不冒充支持。功能旗标来自官方类别，图标为本项目自行绘制的SVG编号徽标。

用户已明确批准：仅本批课程模拟Review豁免必须拥有商品的条件，正常评价业务规则不变，不生成订单、支付或Library。每条评价标注“课程模拟评价”，从自行编写的游戏玩法主题与主观评价句库按种子组合，变化句序和长度，不采集/复制真实玩家评论。生成样本不是Steam官方口碑统计，低比例只反映模拟评价者的主观选择。SHA256和SQL统计用于复核，实际部署结果以status和日志为准。

模拟用户使用example.test邮箱与独立盐的{bcrypt} BCrypt cost12哈希；演示口令沿用SdeamTest!2026。种子决定评价及时间，不决定密码盐；已生成的simulated-users.json供复用。每个用户每商品最多1条，注册先于评价，评价不早于发行且不晚于生成时刻。复用原用户，不改其资料；人数不足时只增量创建。

2026-12-11组合包文案覆盖层为sql/catalog/bundle-presentation.json；refresh_bundle_presentation.py仅事务更新1046～1049的名称、简介和介绍，备份原文并导出003增量。已在当前库执行，不重跑全目录部署。原manifest/plan/catalog.sql保留为采集迁移快照。
