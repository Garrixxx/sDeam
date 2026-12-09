# 项目当前状态

最后更新：2026-12-09（北京时间）

本文件是当前开发状态的唯一权威入口，滚动维护；工作历史见 [logs](../logs/)，设计依据见 [设计索引](../design/README.md)，重要选择及确认状态见 [decisions](../decisions/decisions.md)。

## 当前阶段

当前源码为24实体、24表/105字段SQL（新增每日人工推荐）；24实体通过Java17单独编译，全量/增量SQL在独立MySQL临时库验证通过。现有本地sdeam仍23表，本轮未升级且原表结构和全部数据指纹未变。标签已实现，搜索历史8个集成测试通过；详情待完整测试。首页已有用户编写的DTO和Controller入口，但Service缺少getStoreHome，业务未完成。精确规则见[契约V0.5](../design/product-browsing-api.md)。

前端视觉及Vue 3 + Vite + JavaScript + Vue Router + Fetch已确认。frontend/仍是不完整草稿，无可运行页面或联调成果；旧详情路径和搜索参数待同步。首页三栏目、人工排期、条目DTO继承已确认，特惠门槛/数量及最新发行数量待确认；本次只新增实体、SQL并同步文档。

## 任务与模块进度

| 任务编号 | 任务描述 | 状态 | 相关文件 | 下一步或阻塞 |
| ---- | ---- | -- | ---- | ------ |
| DOC-001 | 建立 AI 协作及文档管理体系 | 已完成 | [规范](../../AGENTS.md)、[设计索引](../design/README.md)、[决策](../decisions/decisions.md)、[验证记录](../logs/2026-12-03.md) | 目录、链接、格式及变更范围检查通过 |
| PLAN-001 | 确认本期范围与开发顺序，审核现有报告 | 待开始 | [需求与范围](../design/requirements.md)、[设计索引](../design/README.md) | 用户确定优先级，核实报告编写人与审核信息 |
| ENV-001 | 验证初始工程构建、数据源与启动 | 待验证 | [pom.xml](../../pom.xml)、[应用配置](../../src/main/resources/application.yaml)、[初始测试](../../src/test/java/com/example/sdeam/SDeamApplicationTests.java) | 历史测试通过；本轮Maven离线缺父POM缓存，未进入源码编译；首页Service方法尚缺，待用户完成后复验 |
| ENTITY-001 | 落实 24 个实体数据模型 | 已完成 | [Entity 源码](../../src/main/java/com/example/sdeam/entity/)、[实体设计](../design/entities.md) | 新增FeaturedProduct，共24类/105字段；Java17兼容编译通过；首页业务由用户继续实现 |
| DB-001 | 数据库实际表结构与约束设计 | 已完成 | [schema](../../sql/schema.sql)、[data](../../sql/data.sql)、[reset](../../sql/reset.sql) | 用户明确确认后已重建本地 sdeam；MySQL 实测23表/102字段、30外键、9唯一约束、32 CHECK，20项一致性诊断零异常，7项非法写入被正确拒绝 |
| AUTH-001 | 用户及管理员登录、退出与权限 | 待开始 | [DEC-002、DEC-007](../decisions/decisions.md)、报告接口 01～02 | 已确定后续使用 Spring Security，测试哈希为 BCrypt；完整认证与部署方案仍待确认，当前无实现 |
| DB-002 | 每日推荐表与全量/增量SQL | 已完成 | [SQL说明](../../sql/README.md)、[新增实体](../../src/main/java/com/example/sdeam/entity/FeaturedProduct.java) | 临时MySQL库验证24表/105字段、10条排期及约束通过；现有sdeam未执行增量，部署单独跟踪DB-003 |
| DB-003 | 在现有本地库应用推荐表增量 | 待开始 | [增量建表](../../sql/migrations/001_featured_product_schema.sql)、[可选数据](../../sql/migrations/002_featured_product_data.sql) | 已只读确认23表且无推荐表；本次仅交付脚本，没有操作现有库 |
| GAME-001 | 商品浏览、搜索与详情 | 进行中 | [契约V0.5](../design/product-browsing-api.md)、[搜索测试](../../src/test/java/com/example/sdeam/ProductSearchTest.java) | 搜索历史测试通过；详情待完整测试；首页DTO与Controller已有用户草稿，Service缺方法；本次未编写业务代码，前端未联调 |
| CART-001 | 购物车管理 | 待开始 | [接口报告入口](../design/README.md)，接口 05～07 | 当前无实现 |
| LIB-001 | 游戏库查询与拥有关系 | 待开始 | [接口报告入口](../design/README.md)，接口 08 | 当前无实现，依赖数据库与交易规则 |
| ORDER-001 | 购买、赠送、付款及订单查询 | 待开始 | [实体设计](../design/entities.md)、[决策记录](../decisions/decisions.md)、报告接口 09～12 | 已有订单、支付、礼物及状态历史实体；接口与业务逻辑未实现，支付方案等仍待确认 |
| REFUND-001 | 退款 | 待开始 | [实体设计](../design/entities.md)、[决策记录](../decisions/decisions.md)、报告接口 13 | 仅独立购买的游戏可申请退款已确认；退款期限等仍待确认，尚无业务实现 |
| REVIEW-001 | 商品评价 | 待开始 | [实体设计](../design/entities.md)、报告接口 14 | 已有 Review 实体；评测资格校验与增删改查未实现；搜索好评率排序已用 SQL 聚合 |
| ADMIN-001 | 后台游戏维护与订单查询 | 待开始 | [接口报告入口](../design/README.md)，接口 15～20 | 当前无实现 |
| UI-001 | 编写前端视觉、组件及交互规范初稿 | 已完成 | [前端设计索引](../design/frontend/README.md)、[检查记录](../design/frontend/verification.md) | 初稿已检查，不代表用户定稿；原报告补回后需再核对接口 |
| UI-002 | 制作六页效果图与组件/商品变体附图 | 已完成 | [页面布局及图片入口](../design/frontend/page-layouts.md)、[检查记录](../design/frontend/verification.md) | 七张PNG及对应SVG已输出检查；媒体为宣传图裁切，现场Steam比对仍受限 |
| UI-003 | 用户审查前端设计初稿 | 已完成 | [前端设计索引](../design/frontend/README.md)、[DEC-006](../decisions/decisions.md) | 用户本次明确视觉已确定；已核对现有图稿与规范入口，不代表页面实测通过 |
| UI-004 | 前端工程初始化 | 进行中 | [技术设计](../design/frontend/technical-design.md)、frontend/ | 技术已确认；早期草稿不完整，安装已中止；等契约审核后再继续 |
| UI-005 | 正式前端页面与业务交互开发 | 待开始 | [前端设计索引](../design/frontend/README.md) | 先审核商品浏览契约，之后使用 Mock 开发；尚无可运行页面 |

这些任务用于现状盘点，不代表本次已授权实现全部模块，也不设定开发先后顺序。

## 正在进行与下一步

DB-001 已完成：旧版17表备份后，经用户明确确认重建本地 sdeam；三份 SQL 和 MySQL 实测均通过，废弃表已移除。商品图片和功能图标的 /uploads/ 资源全部待补，详见 data.sql 注释；当前已有搜索与标签接口代码，认证尚未实现。

当前聚焦GAME-001：搜索及20/100后端分页保持原实现；详情待测试。首页按契约第4节由用户继续实现；推荐表及增量脚本已交付，现有库尚未应用。前端三栏目相关规范已同步，旧图稿只作视觉参考，不能据图恢复第四栏目或确定展示数量。

## 当前问题与阻塞

- 待确认设计与资料问题统一见 [决策记录](../decisions/decisions.md) 和 [设计索引的资料状态](../design/README.md)，本次不替用户决定。
- 历史已备份并重建旧sdeam；本次只读确认现有库23表、推荐表不存在，另用临时库验证新增SQL，未运行应用上下文或监听端口测试。
- 本次Maven离线compile在解析Spring Boot 4.2.0父POM时失败（当前缓存缺失），未进入源码编译或运行测试；另静态发现Controller调用的getStoreHome尚未在Service定义。24实体单独编译及SQL验证通过，不能据此宣称整个应用构建或接口测试通过。
- 当前接口概要见接口汇总；最新设计以契约V0.5为准，首页见第4节、搜索见第5节、详情见第6节；前端旧路径及参数差异、后端待修复问题见第10节。旧接口报告仅历史参考，见[设计索引](../design/README.md)。
- 当前仓库缺少旧文档引用的接口报告 DOCX、用例图 drawio 及 PNG 原件；商品浏览已可依据新接口汇总、实体与视觉制定契约，不将旧报告缺失列为本模块当前阻塞。
- 本次浏览器访问Steam的自动审批因连接中断未完成，未进行现场DOM/CSS/交互与多宽度实测；前端初稿基于官方公开内容和明确标注的历史截图，详细限制见 [参考研究](../design/frontend/references/README.md)。
