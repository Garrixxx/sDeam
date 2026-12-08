# 项目当前状态

最后更新：2026-12-08（北京时间）

本文件是当前开发状态的唯一权威入口，滚动维护；工作历史见 [logs](../logs/)，设计依据见 [设计索引](../design/README.md)，重要选择及确认状态见 [decisions](../decisions/decisions.md)。

## 当前阶段

项目已完成23个实体，并新增数据库结构及模拟数据 SQL。现有 TagMapper 草稿保持不变，本次未新增业务代码；实体独立编译通过，本地 MySQL 连接已验证，完整工程构建仍待验证。

前端现有视觉已由用户确认，技术采用 Vue 3 + Vite + JavaScript + Vue Router + Fetch。商品浏览接口契约 V0.1 已编写，待用户审核；审核后再以 Mock 开发前端，后端由用户按同一契约独立实现，完成后联调。frontend/ 存有本次早期创建的不完整草稿，已停止开发，未作为可运行成果；清理被自动审批拒绝，暂保留。

## 任务与模块进度

| 任务编号 | 任务描述 | 状态 | 相关文件 | 下一步或阻塞 |
| ---- | ---- | -- | ---- | ------ |
| DOC-001 | 建立 AI 协作及文档管理体系 | 已完成 | [规范](../../AGENTS.md)、[设计索引](../design/README.md)、[决策](../decisions/decisions.md)、[验证记录](../logs/2026-12-03.md) | 目录、链接、格式及变更范围检查通过 |
| PLAN-001 | 确认本期范围与开发顺序，审核现有报告 | 待开始 | [需求与范围](../design/requirements.md)、[设计索引](../design/README.md) | 用户确定优先级，核实报告编写人与审核信息 |
| ENV-001 | 验证初始工程构建、数据源与启动 | 待验证 | [pom.xml](../../pom.xml)、[应用配置](../../src/main/resources/application.yaml)、[初始测试](../../src/test/java/com/example/sdeam/SDeamApplicationTests.java) | 历史构建失败记录保留；现有数据源可连接本地 MySQL，数据库重建已验收；本次未执行应用启动或上下文测试 |
| ENTITY-001 | 落实 23 个实体数据模型 | 已完成 | [Entity 源码](../../src/main/java/com/example/sdeam/entity/)、[实体设计](../design/entities.md) | 23类、102字段及访问方法核对通过，Java17兼容编译通过；数据库约束见 DB-001，业务逻辑尚未实现 |
| DB-001 | 数据库实际表结构与约束设计 | 已完成 | [schema](../../sql/schema.sql)、[data](../../sql/data.sql)、[reset](../../sql/reset.sql) | 用户明确确认后已重建本地 sdeam；MySQL 实测23表/102字段、30外键、9唯一约束、32 CHECK，20项一致性诊断零异常，7项非法写入被正确拒绝 |
| AUTH-001 | 用户及管理员登录、退出与权限 | 待开始 | [DEC-002、DEC-007](../decisions/decisions.md)、报告接口 01～02 | 已确定后续使用 Spring Security，测试哈希为 BCrypt；完整认证与部署方案仍待确认，当前无实现 |
| GAME-001 | 商品浏览、搜索与详情 | 进行中 | [契约 V0.1](../design/product-browsing-api.md)、[接口汇总](../开发文档/接口汇总.xlsx) 编号 6～9 | 待审核契约；之后 Mock 前端开发，后端由用户独立实现，最后联调 |
| CART-001 | 购物车管理 | 待开始 | [接口报告入口](../design/README.md)，接口 05～07 | 当前无实现 |
| LIB-001 | 游戏库查询与拥有关系 | 待开始 | [接口报告入口](../design/README.md)，接口 08 | 当前无实现，依赖数据库与交易规则 |
| ORDER-001 | 购买、赠送、付款及订单查询 | 待开始 | [实体设计](../design/entities.md)、[决策记录](../decisions/decisions.md)、报告接口 09～12 | 已有订单、支付、礼物及状态历史实体；接口与业务逻辑未实现，支付方案等仍待确认 |
| REFUND-001 | 退款 | 待开始 | [实体设计](../design/entities.md)、[决策记录](../decisions/decisions.md)、报告接口 13 | 仅独立购买的游戏可申请退款已确认；退款期限等仍待确认，尚无业务实现 |
| REVIEW-001 | 商品评价 | 待开始 | [实体设计](../design/entities.md)、报告接口 14 | 已有 Review 实体；评测资格校验、增删改查及 SQL 聚合未实现 |
| ADMIN-001 | 后台游戏维护与订单查询 | 待开始 | [接口报告入口](../design/README.md)，接口 15～20 | 当前无实现 |
| UI-001 | 编写前端视觉、组件及交互规范初稿 | 已完成 | [前端设计索引](../design/frontend/README.md)、[检查记录](../design/frontend/verification.md) | 初稿已检查，不代表用户定稿；原报告补回后需再核对接口 |
| UI-002 | 制作六页效果图与组件/商品变体附图 | 已完成 | [页面布局及图片入口](../design/frontend/page-layouts.md)、[检查记录](../design/frontend/verification.md) | 七张PNG及对应SVG已输出检查；媒体为宣传图裁切，现场Steam比对仍受限 |
| UI-003 | 用户审查前端设计初稿 | 已完成 | [前端设计索引](../design/frontend/README.md)、[DEC-006](../decisions/decisions.md) | 用户本次明确视觉已确定；已核对现有图稿与规范入口，不代表页面实测通过 |
| UI-004 | 前端工程初始化 | 进行中 | [技术设计](../design/frontend/technical-design.md)、frontend/ | 技术已确认；早期草稿不完整，安装已中止；等契约审核后再继续 |
| UI-005 | 正式前端页面与业务交互开发 | 待开始 | [前端设计索引](../design/frontend/README.md) | 先审核商品浏览契约，之后使用 Mock 开发；尚无可运行页面 |

这些任务用于现状盘点，不代表本次已授权实现全部模块，也不设定开发先后顺序。

## 正在进行与下一步

DB-001 已完成：旧版17表备份后，经用户明确确认重建本地 sdeam；三份 SQL 和 MySQL 实测均通过，废弃表已移除。商品图片和功能图标的 /uploads/ 资源全部待补，详见 data.sql 注释；未实现任何业务接口或认证。

当前聚焦 GAME-001：[商品浏览接口契约 V0.1](../design/product-browsing-api.md) 已提交审核，字段、参数、分页、栏目规则与异常均尚未获批。不依据自行假定字段继续开发；审核后按同一契约进行 Mock 前端和后端独立实现。其他模块开发顺序仍由用户选择。

## 当前问题与阻塞

- 待确认设计与资料问题统一见 [决策记录](../decisions/decisions.md) 和 [设计索引的资料状态](../design/README.md)，本次不替用户决定。
- 已使用现有配置连接本地 MySQL 并备份旧 sdeam；未运行应用上下文测试，不代表应用可启动。
- 当前实体已通过独立编译，但完整 Maven 工程编译尚未通过；具体失败信息见 ENV-001，不将实体编译通过视为应用可运行。
- 当前接口概要以新补充的接口汇总为入口；字段级契约仍待审核。旧接口报告仅作为历史参考，适用范围见 [设计索引](../design/README.md)。
- 当前仓库缺少旧文档引用的接口报告 DOCX、用例图 drawio 及 PNG 原件；商品浏览已可依据新接口汇总、实体与视觉制定契约，不将旧报告缺失列为本模块当前阻塞。
- 本次浏览器访问Steam的自动审批因连接中断未完成，未进行现场DOM/CSS/交互与多宽度实测；前端初稿基于官方公开内容和明确标注的历史截图，详细限制见 [参考研究](../design/frontend/references/README.md)。
