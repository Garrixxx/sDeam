# 实体设计与业务约定

## 来源与适用范围

依据用户于 2026-12-03 提供的《sDeam 项目：完善实体设计与新增评论模块》任务落实。该任务明确授权实现 23 个 Entity；随后用户授权同步项目文档。此处维护当前模型相关规则，决策依据见 [DEC-004](../decisions/decisions.md)，实现进度见 [status](../status/status.md)。

本设计替代旧接口报告中冲突的概念实体及相关业务规则；旧报告的接口参数、响应和其他未确认方案仍需审核。未实现接口或业务校验；2026-12-08 已完成数据库 SQL、测试数据及本地重建验收。

## 实体清单与字段来源

精确字段、Java 类型及访问方法以 [entity 包源码](../../src/main/java/com/example/sdeam/entity/) 为唯一维护来源，不在文档复制完整属性表。数据库 PK、FK、UK、联合约束和行内 CHECK 维护于 [schema.sql](../../sql/schema.sql)，已在本地 MySQL 实测。

| 范围 | Entity 类 |
| ---- | ---- |
| 用户 | User |
| 商品及详情 | Product、Game、Dlc、Bundle、Tag、GameTag、BundleComponent、GameScreenshot、Language、GameLanguage、Feature、GameFeature |
| 购物车 | Cart、CartItem |
| 订单及交易 | Order、OrderItem、Payment、Refund、Gift、OrderStatusHistory |
| 游戏库 | Library |
| 评测 | Review |

共 23 类、102 个字段，全部直接位于 `com.example.sdeam.entity`，没有模块子包。使用普通 POJO、private 字段、无参构造及 Getter/Setter；关联只保存 ID，不使用继承或关联对象集合。金额与优惠比例为 BigDecimal，日期与时间为 LocalDate、LocalDateTime；状态、商品类型和购买方式暂用 String，不新增框架、依赖或枚举。

## 商品详情与价格

- Product 保存公共信息，商品类型为 GAME、DLC、BUNDLE，上架状态为 ON_SALE、OFF_SALE。
- 介绍分为 shortDescription 和 detailedDescription，后者存 Markdown；封面、截图及图标仅保存访问路径。
- Game 以 productId 同时作为主键及关联 Product 的外键，不保留 gameId、ratingScore；系统要求保存完整最低配置和推荐配置文本，不拆分硬件字段。
- GameLanguage 分别记录界面、配音、字幕支持；Feature 仅展示单人、联机、成就、云存档等信息，不代表实现这些功能。
- discountRate 表示优惠比例，范围 0～1，0.2 表示优惠 20%。Game、Dlc 保存基础价格；Bundle 不保存价格，按组成商品基础价格之和及捆绑包自身折扣计算。
- BundleComponent 组成固定，不允许捆绑包嵌套捆绑包。

## 订单、退款及所有权

- 一个 Order 表示一次订单，一个 OrderItem 表示订单内一件商品，Payment 对应整个订单。
- CartItem 不保存数量和价格；CartItem、OrderItem 的 purchaseType 为 SELF 或 GIFT，recipientId 可为空。
- OrderItem 保存购买时原价、优惠比例和成交价作为交易快照；不保存组成快照，不使用 OrderItemComponent（本次实现前仓库也不存在该类）。
- Order.totalAmount 保存原始订单总金额，不因退款改变；Order 保存当前状态，OrderStatusHistory 记录每次变化后的状态及时间。
- 订单状态为 PENDING_PAYMENT、PAID、CANCELLED、PARTIALLY_REFUNDED、REFUNDED；支付状态为 PENDING、SUCCESS、FAILED；退款状态为 PENDING、SUCCESS、REJECTED。
- 仅独立购买的游戏可以申请退款，不支持捆绑包内商品单独退款；退款期限等未在本次任务确认，继续按决策记录跟踪。
- Gift 状态为 PENDING、ACCEPTED、DECLINED；赠送者、接收者及商品通过 OrderItem 和 Order 获取，不重复保存 ID。具体赠送流程尚未实现。
- Library 只记录游戏和 DLC 的所有权，不记录捆绑包本身；购买捆绑包时分别加入组成商品。每个用户对同一个商品只能有一条所有权记录，来源关联 OrderItem。

## 评测

- 游戏、DLC、捆绑包都支持评测；仅合法获得对应商品的用户可发表，每个用户对同一个商品最多一条，可修改或删除自己的评测，可浏览他人评测。
- Review 使用 Boolean recommended 表示推荐或不推荐，不使用五星评分；暂不实现回复、点赞或举报。
- 好评率及评测总数后续使用 SQL 聚合，不作为实体持久化字段。好评率 = 推荐评测数量 / 全部评测数量 × 100%；没有评测时显示“暂无评价”。

## 数据库脚本与约束

- 2026-12-08 新增 [schema.sql](../../sql/schema.sql)、[data.sql](../../sql/data.sql) 和 [reset.sql](../../sql/reset.sql)，实现下列约束；实际重建进度以 status 为准。上文关于未实现 SQL 的描述指实体初次落地阶段。
- MySQL 至少8.0.16以执行 CHECK；InnoDB、utf8mb4，表名和字段采用小写 snake_case。User、Order 使用 `user`、`order`，SQL 标识符一律使用反引号；现有 TagMapper 使用大写 Tag，本机 lower_case_table_names=1 可用，后续跨平台需注意大小写。本次不改 Mapper。
- 跨表的类型匹配、不嵌套、评测资格、退款范围及所有权来源由后续业务事务校验；不增加触发器或接口。data.sql 附初始化数据诊断查询，未确认的退款期限、支付方案、拒收礼物结算不因此定稿。
- 测试密码采用 `{bcrypt}` 前缀 BCrypt，cost=12、独立随机盐，供后续 Spring Security DelegatingPasswordEncoder 校验；账号口令见 data.sql。没有认证实现，未验证应用登录。
- 图片统一使用 `/uploads/products/{id}/...`、`/uploads/features/{id}.svg`，全部待补；文档参考图不视为已部署资源。

- User.username、User.email、Tag.name、Language.name、Feature.name 唯一；Cart.userId、Gift.orderItemId 唯一。
- GameTag、BundleComponent、GameLanguage、GameFeature 分别采用源码注释所示的两个关联 ID 组成联合主键。
- Library、Review 分别对 userId 与 productId 建立联合唯一约束。
- Game、Dlc、Bundle 的 productId 同时为主键和 Product 外键；其余外键及可空字段按源码注释落实。本地 sdeam 已重建并验证23表/102字段；测试数据20项跨表诊断零异常，不代表业务接口已实现。
