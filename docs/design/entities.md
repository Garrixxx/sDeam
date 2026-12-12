# 实体设计与业务约定

## 来源与适用范围

依据用户于 2026-12-03 提供的《sDeam 项目：完善实体设计与新增评论模块》任务落实。该任务明确授权实现 23 个 Entity；随后用户授权同步项目文档。此处维护当前模型相关规则，决策依据见 [DEC-004](../decisions/decisions.md)，实现进度见 [status](../status/status.md)。

本设计替代旧接口报告中冲突的概念实体及相关业务规则；旧报告的接口参数、响应和其他未确认方案仍需审核。未实现接口或业务校验；2026-12-08 已完成数据库 SQL、测试数据及本地重建验收。

## 实体清单与字段来源

精确字段、Java 类型及访问方法以 [entity 包源码](../../src/main/java/com/example/sdeam/entity/) 为唯一维护来源，不在文档复制完整属性表。数据库 PK、FK、UK、联合约束和行内 CHECK 维护于 [schema.sql](../../sql/schema.sql)，原23表已在本地 MySQL 实测；新增表已通过独立临时库验证，本地增量部署状态统一见 [status](../status/status.md) 的DB-003。

| 范围 | Entity 类 |
| ---- | ---- |
| 用户 | User、Friendship、Notification |
| 商品及详情 | FeaturedProduct、Product、Game、Dlc、Bundle、Tag、GameTag、BundleComponent、GameScreenshot、Language、GameLanguage、Feature、GameFeature |
| 购物车 | Cart、CartItem |
| 订单及交易 | Order、OrderItem、OrderItemComponent、Payment、Refund、Gift、OrderStatusHistory |
| 游戏库 | Library |
| 评测 | Review |

共 27 类，均位于 `com.example.sdeam.entity`。成交分项使用不可变 record，其余使用普通 POJO；关联只保存 ID，不使用继承或关联对象集合。金额与优惠比例为 BigDecimal，日期与时间为 LocalDate、LocalDateTime；状态、商品类型和购买方式暂用 String，不新增框架、依赖或枚举。

## 账号字段

- `User.userId` 是内部关联标识。好友、通知、评论、订单和礼物继续通过该 ID 关联。
- `User.username` 是唯一且不可修改的登录账号。`User.email` 是唯一且可修改的邮箱登录凭据。
- `User.nickname` 是非唯一、可修改的公开显示名。006 增量为已有账号使用其 username 作为初始昵称。公开 DTO 保留 username 以区分同名账号。校验和接口见[用户契约](user-module.md)。

## 商品详情与价格

- Product 保存公共信息，商品类型为 GAME、DLC、BUNDLE，上架状态为 ON_SALE、OFF_SALE。
- 介绍分为 shortDescription 和 detailedDescription，后者存 Markdown；封面、截图及图标仅保存访问路径。
- Game 以 productId 同时作为主键及关联 Product 的外键，不保留 gameId、ratingScore；系统要求保存完整最低配置和推荐配置文本，不拆分硬件字段。
- GameLanguage 的界面、配音、字幕字段在数据库及Entity中保留；2026-12-09确认商品详情仅返回语言ID与名称，不展示三类支持情况，具体响应见[商品浏览契约](product-browsing-api.md#6-标签与商品详情)。Feature仅展示单人、联机、成就、云存档等信息，不代表实现这些功能。
- discountRate 表示优惠比例，范围 0～1，0.2 表示优惠 20%。Game、Dlc 保存基础价格；Bundle 不保存价格，按组成商品基础价格之和及捆绑包自身折扣计算。
- BundleComponent 组成固定，不允许捆绑包嵌套捆绑包。

## 订单、退款及所有权

- 一个 Order 表示一次订单，一个 OrderItem 表示订单内一件商品，Payment 对应整个订单。
- CartItem 不保存数量和价格；CartItem、OrderItem 的 purchaseType 为 SELF 或 GIFT，recipientId 可为空。
- OrderItem 保存购买时原价、优惠比例和成交价作为交易快照；OrderItemComponent 记录实际购买的 Game 或 DLC 及其历史分摊价格。
- Order.totalAmount 保存原始订单总金额，不因退款改变；Order 保存当前状态，OrderStatusHistory 记录每次变化后的状态及时间。
- 订单状态为 PENDING_PAYMENT、PAID、CANCELLED、PARTIALLY_REFUNDED、REFUNDED；支付状态为 PENDING、SUCCESS、FAILED；退款状态为 PENDING、SUCCESS、REJECTED。
- 普通退款可针对独立自购游戏或自购包内游戏。资格与 120 分钟边界见[交易规则](transaction-module.md)。
- Gift 状态为 PENDING、ACCEPTED、DECLINED；赠送者、接收者及商品通过 OrderItem 和 Order 获取，不重复保存 ID。领取入库，拒收按历史成交分项退款。
- Library 只记录游戏和 DLC 的所有权，不记录捆绑包本身；购买捆绑包时分别加入组成商品。每个用户对同一个商品只能有一条所有权记录，新记录关联 OrderItem 和具体成交分项，记录模拟游玩分钟数。

## 评测

- 游戏与 DLC 支持评测；仅合法获得对应商品的用户可发表，每个用户对同一个商品最多一条，可修改或删除自己的评测，可浏览他人评测。
- Review 使用 Boolean recommended 表示推荐或不推荐，不使用五星评分；暂不实现回复、点赞或举报。
- 好评率及评测总数后续使用 SQL 聚合，不作为实体持久化字段。好评率 = 推荐评测数量 / 全部评测数量 × 100%；没有评测时显示“暂无评价”。

## 数据库脚本与约束

- 2026-12-08 新增 [schema.sql](../../sql/schema.sql)、[data.sql](../../sql/data.sql) 和 [reset.sql](../../sql/reset.sql)，实现下列约束；实际重建进度以 status 为准。上文关于未实现 SQL 的描述指实体初次落地阶段。
- MySQL 至少8.0.16以执行 CHECK；InnoDB、utf8mb4，表名和字段采用小写 snake_case。User、Order 使用 `user`、`order`，SQL 标识符一律使用反引号；现有 TagMapper 使用大写 Tag，本机 lower_case_table_names=1 可用，后续跨平台需注意大小写。本次不改 Mapper。
- 跨表的类型匹配、不嵌套、评测资格、退款范围及所有权来源由后续业务事务校验；不增加触发器或接口。data.sql 附初始化数据诊断查询，当前退款、支付及礼物规则见[交易规则](transaction-module.md)。
- 测试密码采用 `{bcrypt}` 前缀 BCrypt，cost=12、独立随机盐，供后续 Spring Security DelegatingPasswordEncoder 校验；账号口令见 data.sql。没有认证实现，未验证应用登录。
- 图片统一使用 `/uploads/products/{id}/...`、`/uploads/features/{id}.svg`，全部待补；文档参考图不视为已部署资源。

- User.username、User.email、Tag.name、Language.name、Feature.name 唯一；Cart.userId、Gift.orderItemId 唯一。
- GameTag、BundleComponent、GameLanguage、GameFeature 分别采用源码注释所示的两个关联 ID 组成联合主键。
- Library、Review 分别对 userId 与 productId 建立联合唯一约束。
- Game、Dlc、Bundle 的 productId 同时为主键和 Product 外键；其余外键及可空字段按源码注释落实。本地 sdeam 已重建并验证23表/102字段；测试数据20项跨表诊断零异常，不代表业务接口已实现。

## 每日人工推荐（2026-12-09确认）

新增 [FeaturedProduct.java](../../src/main/java/com/example/sdeam/entity/FeaturedProduct.java)，使用 Integer productId、LocalDate featuredDate、Integer sortOrder；普通POJO风格与其他实体一致。

- Product到FeaturedProduct为一对多；product_id与featured_date联合主键，同一商品可跨日推荐，同日不可重复。
- featured_date与sort_order联合唯一，sort_order非空且>=1；位置可有空隙。日期和商品ID均非空。
- product_id外键关联product.product_id，沿用fk_featured_product_product_id命名及ON DELETE/UPDATE RESTRICT；删除商品前需先处理推荐关联，商品下架不删除排期，由查询过滤。
- 可推荐Game、DLC、Bundle；只存ID、日期与顺序，不冗余名称、封面、价格或统计。查询与DTO规则以[首页契约第4节](product-browsing-api.md)为准。
- 当前源码/SQL为24实体、24表、105字段，31外键、10个UNIQUE约束（不含主键）、33个CHECK；旧23表/102字段的本地验收为历史记录，不能解释为新增表已部署。
- 新库按schema.sql再data.sql；既有库按[增量说明](../../sql/README.md)执行，不运行reset或全量data。

本次课程模拟评价例外见[DEC-012](../decisions/decisions.md)：仅新目录本批1624条模拟评价获用户明确豁免拥有校验，正常业务仍须合法获得商品；不补造交易或Library。真实目录、媒体及已知资料缺失见[数据报告](../../sql/catalog/REPORT.md)。

## 用户模块补充（2026-12-11）

新增Friendship、Notification，普通POJO/Integer ID；数据库无向用户对另有2个生成列，仅用于唯一性，不重复映射为实体属性。现在26表/120数据库列；好友、通知及手动礼物通知边界见[当前契约](user-module.md)，SQL以[004增量](../../sql/migrations/004_user_social.sql)为准。本任务不改交易表及Review实体。
