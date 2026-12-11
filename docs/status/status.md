# 项目当前状态

最后更新：2026-12-11（北京时间）

本文件是当前开发状态的唯一权威入口，滚动维护；工作历史见 [logs](../logs/)，设计依据见 [设计索引](../design/README.md)，重要选择及确认状态见 [decisions](../decisions/decisions.md)。

## 当前阶段

当前源码24实体、24表/105字段；推荐表增量已部署。真实目录已迁移：40款Game、6款DLC、4个课程演示Bundle在售，原39商品保留并下架。新增60模拟用户及1624模拟评价，历史20用户/125评价和交易相关表保持不变。编译通过；真实HTTP验证标签、搜索、首页、50详情和259个资源地址通过；配置缺失与完整清单见[数据验收报告](../../sql/catalog/REPORT.md)。

商品浏览前端已实现并通过真实接口和Chrome操作验收：Vue 3/Vite/JavaScript/Router/Fetch，首页三栏目、搜索筛选分页、Game/DLC/Bundle详情；本地资源由Spring Boot映射，Vite代理/api及/uploads。验收范围和实际截图见[运行验收](../acceptance/store/README.md)。未扩展交易或认证。

## 任务与模块进度

| 任务编号 | 任务描述 | 状态 | 相关文件 | 下一步或阻塞 |
| ---- | ---- | -- | ---- | ------ |
| DOC-001 | 建立 AI 协作及文档管理体系 | 已完成 | [规范](../../AGENTS.md)、[设计索引](../design/README.md)、[决策](../decisions/decisions.md)、[验证记录](../logs/2026-12-03.md) | 目录、链接、格式及变更范围检查通过 |
| PLAN-001 | 确认本期范围与开发顺序，审核现有报告 | 待开始 | [需求与范围](../design/requirements.md)、[设计索引](../design/README.md) | 用户确定优先级，核实报告编写人与审核信息 |
| ENV-001 | 验证工程构建、数据源与启动 | 已完成 | [配置](../../src/main/resources/application.yaml)、[验收](../acceptance/store/README.md) | Maven compile及指定10项测试通过；18080真实服务、MySQL与5173前端联调通过；未跑完整Maven test |
| ENTITY-001 | 落实 24 个实体数据模型 | 已完成 | [Entity 源码](../../src/main/java/com/example/sdeam/entity/)、[实体设计](../design/entities.md) | 新增FeaturedProduct，共24类/105字段；Java17兼容编译通过；首页三栏目已通过真实HTTP验证 |
| DB-001 | 数据库实际表结构与约束设计 | 已完成 | [schema](../../sql/schema.sql)、[data](../../sql/data.sql)、[reset](../../sql/reset.sql) | 用户明确确认后已重建本地 sdeam；MySQL 实测23表/102字段、30外键、9唯一约束、32 CHECK，20项一致性诊断零异常，7项非法写入被正确拒绝 |
| AUTH-001 | 用户及管理员登录、退出与权限 | 待开始 | [DEC-002、DEC-007](../decisions/decisions.md)、报告接口 01～02 | 已确定后续使用 Spring Security，测试哈希为 BCrypt；完整认证与部署方案仍待确认，当前无实现 |
| DB-002 | 每日推荐表与全量/增量SQL | 已完成 | [SQL说明](../../sql/README.md)、[新增实体](../../src/main/java/com/example/sdeam/entity/FeaturedProduct.java) | 临时MySQL库验证24表/105字段、10条排期及约束通过；本地部署见DB-003 |
| DB-003 | 在现有本地库应用推荐表增量 | 已完成 | [增量建表](../../sql/migrations/001_featured_product_schema.sql)、[可选数据](../../sql/migrations/002_featured_product_data.sql) | 21:28执行001成功，现有库24表；主键、唯一、CHECK及RESTRICT外键核对通过；原23表结构/数据指纹未变。未执行002；后续DATA-001已写入新目录的7天人工推荐排期 |
| DATA-001 | 真实商品目录、媒体与课程模拟评价填充 | 已完成 | [报告](../../sql/catalog/REPORT.md)、[工具](../../scripts/catalog/README.md) | 50在售商品、50封面、200截图；新增60用户/1624评价，临时库及真实HTTP验收通过；缺失配置已标明 |
| GAME-001 | 商品浏览、搜索与详情 | 已完成 | [契约V0.6](../design/product-browsing-api.md)、[验收](../acceptance/store/README.md) | 四接口、50详情、259资源、真实浏览器流程通过；异常关联价格校验已补充；边界与限制见验收 |
| CART-001 | 购物车管理 | 待开始 | [接口报告入口](../design/README.md)，接口 05～07 | 当前无实现 |
| LIB-001 | 游戏库查询与拥有关系 | 待开始 | [接口报告入口](../design/README.md)，接口 08 | 当前无实现，依赖数据库与交易规则 |
| ORDER-001 | 购买、赠送、付款及订单查询 | 待开始 | [实体设计](../design/entities.md)、[决策记录](../decisions/decisions.md)、报告接口 09～12 | 已有订单、支付、礼物及状态历史实体；接口与业务逻辑未实现，支付方案等仍待确认 |
| REFUND-001 | 退款 | 待开始 | [实体设计](../design/entities.md)、[决策记录](../decisions/decisions.md)、报告接口 13 | 仅独立购买的游戏可申请退款已确认；退款期限等仍待确认，尚无业务实现 |
| REVIEW-001 | 商品评价 | 待验证 | [评论契约](../design/review/README.md)、[验收](../acceptance/review/README.md) | 业务层及公开list已实现，隔离MySQL完整24项测试通过；四个登录接口模板待正式SecurityUtils与权限/CSRF集成，Bundle资格待联调 |
| ADMIN-001 | 后台游戏维护与订单查询 | 待开始 | [接口报告入口](../design/README.md)，接口 15～20 | 当前无实现 |
| UI-001 | 编写前端视觉、组件及交互规范初稿 | 已完成 | [前端设计索引](../design/frontend/README.md)、[检查记录](../design/frontend/verification.md) | 初稿已检查，不代表用户定稿；原报告补回后需再核对接口 |
| UI-002 | 制作六页效果图与组件/商品变体附图 | 已完成 | [页面布局及图片入口](../design/frontend/page-layouts.md)、[检查记录](../design/frontend/verification.md) | 七张PNG及对应SVG已输出检查；媒体为宣传图裁切，现场Steam比对仍受限 |
| UI-003 | 用户审查前端设计初稿 | 已完成 | [前端设计索引](../design/frontend/README.md)、[DEC-006](../decisions/decisions.md) | 用户本次明确视觉已确定；已核对现有图稿与规范入口，不代表页面实测通过 |
| UI-004 | 前端工程初始化 | 已完成 | [技术设计](../design/frontend/technical-design.md)、[启动说明](../../frontend/README.md) | 安装锁文件、构建及2项前端测试通过 |
| UI-005 | 正式商品浏览前端与交互 | 已完成 | [源码](../../frontend/src/)、[截图及验收](../acceptance/store/README.md) | 首页、搜索、三类详情真实联调，4种宽度检查通过；购买暂未开放 |

这些任务用于现状盘点，不代表本次已授权实现全部模块，也不设定开发先后顺序。

## 正在进行与下一步

商品浏览模块本次交付完成，启动及复验见[前端说明](../../frontend/README.md)。人工推荐数据由已有7天排期提供，未来日期无排期时显示“今日暂无推荐”，后续按需人工维护。其他模块未开始，不自动扩展。

## 当前问题与限制

- 7款Game缺最低配置、18款缺推荐配置（共18款），前端如实显示缺失说明；不将采集资料缺失当作已补全，清单见[数据报告](../../sql/catalog/REPORT.md)。
- 评测为课程模拟，Bundle为自行编排，价格为采集快照和演示优惠；正常用户评测资格规则保持不变。
- 本轮指定Maven测试10项通过，未重跑完整测试套件；关联损坏价格使用隔离Mapper响应验证，未破坏本地数据制造HTTP 500。
- 浏览器正常流程使用真实接口；网络失败、缺图和恶意Markdown使用明确的请求拦截测试。未进行多浏览器、生产部署或大规模压力验收。
- 历史报告DOCX和用例图原件仍缺失；不阻塞本模块。Steam现场研究限制属于历史参考研究，不代表本次本地页面未实测。
- 当前main分支存在本任务前已有的数据建设及文档改动；本轮保留，未执行commit、push或reset。

## 2026-12-11 当前复核补充

全89件商品详情HTTP通过，但旧下架商品有39封面、90截图及3功能图标缺失，尚未补图；新目录40Game各5截图正常，DLC/Bundle无独立截图模型，详情现说明封面与截图区别。已按本次要求更新4组合包展示文案，其他数据不变；字体与桌面间距微调并通过6种宽度检查。详见[复核记录](../acceptance/store/review-2026-12-11.md)。

## 评论独立分支交付（2026-12-11）

feature/review基于b1a7e60；评论业务与公开接口已验证，正式登录接口仍待集成，不代表main工作区已接入。详见[评论验收](../acceptance/review/README.md)。其他模块进度保持原记录，本分支不推断并行用户模块完成状态。
