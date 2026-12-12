# 数据库初始化与每日推荐增量

MySQL 至少 8.0.16，约束和命名以 [schema.sql](schema.sql) 为准。当前交易迁移后的结构为 27 张表；现有本地库是否已升级以 [status](../docs/status/status.md) 为准。

## 交易增量 005

已部署 004 的本地实例使用 [005](migrations/005_transactions.sql)。运行 `python scripts/transaction/migrate.py --apply` 会保存私有 mysqldump 压缩备份，恢复到唯一命名的测试库并演练升级。比对原库指纹后才执行正式迁移。省略 --apply 仅演练。部署时应暂停其他写入。MySQL DDL 逐句提交，部分执行后应先核查实际结构。备份和恢复副本包含账户数据，仅保存在本机。

新库使用 schema.sql、data.sql，已含 005。独立 Game/DLC 从历史订单回填价格。历史 Bundle 缺少原分摊时保留原拥有记录和空关联，禁用其普通退款。旧游戏按 library_id 生成 119、120、121 分钟模拟时长，新记录从零开始。[本地部署验收](../docs/acceptance/transaction/README.md)

## 账号昵称增量 006

已执行 005 的既有数据库使用 [006](migrations/006_user_nickname.sql)。先备份并在隔离库演练，再在维护窗口依次执行增列、按用户名回填、设为 NOT NULL 并启用非空白检查。DDL 会自动提交，部分执行失败时须先检查实际列状态。昵称沿用用户表字符集与排序规则，允许重复。全新库的 schema.sql、data.sql 和课程目录数据已含昵称，无需再次执行 006。

## 已有数据库：保留业务数据

先确认连接指向目标本地开发实例，可只读检查：

```sql
SELECT DATABASE(), VERSION(), CURRENT_DATE(), @@session.time_zone;
SHOW TABLES FROM `sdeam` LIKE 'featured_product';
SELECT `product_id`, `product_type`, `status`
FROM `sdeam`.`product` WHERE `product_id` IN (1,2,3,28,31,32,37,38);
```

使用 MySQL 客户端，按顺序执行：

```sql
SOURCE sql/migrations/001_featured_product_schema.sql;
-- 可选：安装演示排期
SOURCE sql/migrations/002_featured_product_data.sql;
```

路径相对于客户端工作目录，也可用绝对路径。第一份只创建 featured_product，不改其他表；建表DDL会隐式提交，不能靠事务回滚。表已存在时会报错，停止并用 SHOW CREATE TABLE 检查，不忽略错误继续执行，不自动删除重建。

第二份只插入推荐记录，不更新或删除任何已有排期及业务数据。按北京时间执行当天、明天、昨天安排10条模拟记录，包含三类商品、跨日重复商品和下架过滤案例。整天已有任何排期则跳过该日；商品ID缺失则跳过对应记录，结果查询可检查是否少于10条。应串行运行，避免与人工编辑并发写入。

脚本设置当前连接时区为 +08:00，所有当天日期只求值一次；日期表达式显式转换为DATE，避免UNION的字符排序规则冲突。日期相对执行日生成，不代表永久自动排期：以后需人工继续安排，某天无排期应返回空列表。示例数量只是模拟数据量，不确定接口展示数量。

## 新的空数据库

依次执行 schema.sql、data.sql。商品先于推荐插入，外键校验保持开启；data.sql不适用于已有业务库。reset.sql原本是整库DROP脚本，仍只在另外明确授权重建时手动执行；本次新增表无需运行它。若自行逐表删除，featured_product须先于product删除。

已在独立临时MySQL库验证全量和增量两条路径、约束拒绝、重复初始化及排期保护；临时库已清理。现有本地sdeam的建表部署与可选数据初始化状态统一见[status](../docs/status/status.md)的DB-003，执行记录见[日志](../docs/logs/2026-12-09.md)。

## 真实商品与模拟评价目录

现已交付[真实目录SQL](catalog/catalog.sql)、[完整清单与验收](catalog/REPORT.md)、[来源清单](catalog/manifest.json)及[采集/备份/迁移操作说明](../scripts/catalog/README.md)。既有库由工具核对备份和临时库后应用一次；新库可先schema.sql、data.sql再catalog/catalog.sql。请勿再次重置当前已迁移的本地数据库。

2026-12-11已局部执行[migrations/003_bundle_presentation.sql](migrations/003_bundle_presentation.sql)，仅更正4组合包展示文字。原catalog.sql是历史初始化快照，不用于向现有库重复导入；当前文案见catalog/bundle-presentation.json。

## 用户模块增量004

既有库新增friendship/notification使用[migrations/004_user_social.sql](migrations/004_user_social.sql)，只执行一次，不运行reset。schema.sql已含004，空库初始化不再重复执行增量。可用`python scripts/user_module/apply_local.py`先备份及校验原约束/BCrypt，再建2表；DDL自动提交，部分失败须人工检查，不盲目重试。原user/cart唯一约束不变，未更新任何已有数据。执行记录见[验收](../docs/acceptance/user-module.md)。
