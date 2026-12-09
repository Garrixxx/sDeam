# 数据库初始化与每日推荐增量

MySQL 至少 8.0.16，约束和命名以 [schema.sql](schema.sql) 为准。当前源码为24实体、24表、105字段；现有本地库是否已升级以 [status](../docs/status/status.md) 为准。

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

本次已在独立临时MySQL库验证全量和增量两条路径、约束拒绝、重复初始化及排期保护；临时库已清理。没有在现有sdeam执行增量或全量初始化，原库23张表及全部数据未变。详细验证见[日志](../docs/logs/2026-12-09.md)。
