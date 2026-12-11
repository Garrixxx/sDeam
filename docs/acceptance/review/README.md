# REVIEW-001 验收记录

2026-12-11，北京时间。源码基于b1a7e60，独立feature/review工作树。可复验命令和接口边界见[契约](../../design/review/README.md)，机器摘要见[result.json](result.json)。

## 已执行

随机隔离MySQL schema，载入该分支schema/data，真实生产MyBatis XML及Spring事务代理，完整Maven test通过：24项，0失败、0错误、0跳过；其中ReviewModuleTest 11项、原商品搜索8项、商品详情保护2项、数据源/上下文/标签各1项。Java21运行，编译目标Java17；未改pom或共享配置。测试不监听网络端口，server.port=0。

| 评论测试 | 验证内容 |
| --- | --- |
| anonymousListAndPrivateFields | 无认证MockMvc公开访问200，响应字段数、用户名与隐私字段隔离 |
| filterSortAndPagination | 推荐/不推荐/全部、创建时间主排序与ID同时间排序、升降序、计数/分页、超大偏移、参数归一化及非法sort |
| emptyMissingAndHttpBinding | 无评价空页、商品不存在404/非法ID400、绑定错误400及业务错误消息 |
| createTrimMineAndDuplicate | 拥有者创建、首尾空白处理、时间生成、mine状态、未拥有拒绝、重复409 |
| validationAndLoginRequired | null/空白/超长正文、空推荐、无操作者401、2000汉字边界 |
| unicodeLength | 2000个emoji写入utf8mb4，按码点计数 |
| updateAndDeleteAuthorizationAndStatistics | 非作者修改/删除403、作者修改/删除、不能改productId、保留创建时间、好评率100→50、计数2→1、删后重发 |
| refundKeepsReviewButDisallowsUpdateAndAllowsDelete | 删除临时拥有记录模拟退款，保留评价、不许修改/新增、允许删除、无评价时positiveRate=null |
| missingReviewAndInvalidUpdate | 评论不存在404、非法ID400、非法修改不改变原文 |
| dlcAndBundleUseOnlyDirectOwnership | 三类商品同一直接Library判定，无拥有拒绝；不推断组成拥有 |
| concurrentCreateUsesUniqueConstraint | 两线程并发、独立真实事务：结果201与409，最终唯一一条 |

首次运行有1个测试失败：构造错误请求时重复追加productId，MVC使用首个合法值导致200；已修正测试请求并复验。新增覆盖后最终24项通过。不是通过放宽生产校验让测试通过。

## 未执行与限制

正式Spring Security链、登录/退出、Session/Cookie/CSRF尚未接入；其四个HTTP控制器仍在模板中，不能将Service的401测试解释为已通过匿名HTTP权限验收。无真实浏览器评论区、无生产部署/压力测试。退款测试通过删除隔离库拥有行模拟，不表示交易退款流程已实现。原商品回归为现有8项搜索/2项详情保护及启动相关测试，不是重新验收全目录HTTP/资源。

没有写共享数据库；隔离脚本仅连接MySQL服务创建、操作并清理随机命名临时库，未对共享业务表做写入，也未用全库指纹推断并行开发没有变化。测试夹具的Library/商品类型设置只用于资格分支覆盖，不代表新增交易设计。

## 后续集成验收

按[用户模块集成清单](../../design/review/README.md#用户模块集成清单)启用正式控制器，完成四接口的身份绑定和CSRF真实HTTP测试。Bundle拥有资格仍待交易模块确认；当前按用户任务保守使用直接Library记录，不新增Library写入。
