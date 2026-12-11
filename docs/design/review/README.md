# 评论模块接口与联调

本次用户《sDeam 评论模块（Review）开发任务》确定的详细契约；补充原接口汇总的评论概要，不改变商品浏览契约。当前完成度以 [status](../../status/status.md) 为准，测试证据见 [验收](../../acceptance/review/README.md)。

## 运行边界

独立分支 `feature/review`，基于 `b1a7e60`。分支未包含 main 工作区尚未提交的用户模块，未修改 pom、配置、SecurityConfig、用户/好友/消息/商品代码或 SQL 表结构。

2026-12-11前端集成分支已合并feature/review与main现有认证，按原模板启用ReviewAccountController，并将其加入ReviewExceptionHandler范围。五个接口均已注册，使用正式SecurityUtils；未改变SecurityConfig。独立分支原始交付边界见[历史验收](../../acceptance/review/README.md)，本轮运行验证见[前端联调](../../acceptance/frontend-user-review/README.md)。

## 接口约定

沿用直接DTO、camelCase字段；时间为服务器本地时间的 `yyyy-MM-dd'T'HH:mm:ss`，部署应统一北京时间。评论使用纯文本，前端以文本渲染，禁止 v-html。正文 strip 后1～2000个 Unicode 码点（emoji计一个），数据库为 utf8mb4；推荐值必填 Boolean。请求没有 userId、reviewId 或时间字段；多余 JSON 身份字段不参与业务。PUT 即使携带 productId 也会忽略，不改变归属。

| 方法/路径 | 参数 | 成功响应 | 当前状态 |
| --- | --- | --- | --- |
| GET /api/review/list | productId必填；recommended可选true/false；sort=newest/oldest，默认newest；page默认1，pageSize默认20，最大100 | 200 ReviewPageDTO | 已实现可运行，公开 |
| GET /api/review/mine | productId必填 | 200 MyReviewDTO | 已接入正式认证 |
| POST /api/review | JSON productId、recommended、content | 201 ReviewDTO | 已接入正式认证 |
| PUT /api/review/{reviewId} | JSON recommended、content | 200 ReviewDTO | 已接入正式认证 |
| DELETE /api/review/{reviewId} | 正整数reviewId | 204，无响应体 | 已接入正式认证 |

page小于1时归1；pageSize小于1时归20，大于100截为100；越界页返回空items但保留total。非法数字/布尔绑定400；非法sort400。排序按 created_at，再按 review_id 同向排序，不使用更新时间排序。筛选true/false同时影响items和total。商品存在但无评价返回空页，商品不存在404，下架商品仍可查看。分页为普通offset分页，并发增删时不同请求间数据可能变化。

列表示例：`GET /api/review/list?productId=1&recommended=true&sort=newest&page=1&pageSize=20`

```json
{"items":[{"reviewId":10,"userId":1,"productId":1,"username":"tester01","recommended":true,"content":"推荐","createdAt":"2026-12-11T17:00:00","updatedAt":"2026-12-11T17:00:00"}],"total":1,"page":1,"pageSize":20,"totalPages":1}
```

无评价：`{"items":[],"total":0,"page":1,"pageSize":20,"totalPages":0}`。

发表请求：`{"productId":1,"recommended":true,"content":" 推荐 "}`。返回与列表单个item相同，正文为“推荐”。修改请求：`{"recommended":false,"content":"修改后的体验"}`；创建时间不变，后端刷新updatedAt（秒精度，同秒操作可能相等）。

mine示例：

```json
{"review":null,"ownsProduct":true,"canCreate":true,"canUpdate":false,"canDelete":false}
```

有评论时review为上述item。退款后review保留，ownsProduct/canCreate/canUpdate为false，canDelete为true；未拥有且未评价时review=null且四个状态均false。状态只用于页面提示，写操作仍重新校验。

错误状态：400输入不合法、401未登录、403未拥有或非作者、404商品/评论不存在、409重复评价。列表业务错误响应示例：`{"status":404,"message":"商品不存在"}`。参数绑定错误由Spring MVC处理，其响应体不承诺同一格式；登录/CSRF错误由用户模块处理。集成时将账户控制器加入ReviewExceptionHandler范围，以复用业务错误体。

## 业务与事务

复用Review实体；DTO显式投影用户名，不查询密码或邮箱。资格严格按 `library(user_id,product_id)` 查询。创建/修改事务内对该拥有行 `FOR UPDATE`，与退款删除同一行互斥；不修改Library。创建依靠数据库联合唯一约束兜底并发冲突，转换成409。修改/删除在Service检查作者，SQL再次使用user_id限定，不绑定客户端身份。物理删除；删除不要求Library仍有记录。推荐计数和好评率继续使用ProductMapper动态聚合，无冗余统计字段。

数据库设计已有“Library只记录Game/DLC，捆绑包购买写入组成项”的规则，而本次任务规定未联调前按直接商品Library记录判断。因此正常Bundle用户暂无可用拥有记录时不可发表/修改Bundle评价。**不以拥有全部组成项推断购买过Bundle**；退款后也不删除历史评价。该问题必须由交易/用户负责人确认集成策略，不能默默改变已有拥有模型。测试中的Bundle直接拥有场景仅验证临时规则，不代表交易规则获批。

## 用户模块集成清单（本轮已落实，保留接入说明）

1. 用户模块正式合并，确认 `com.example.sdeam.security.SecurityUtils.getCurrentUserId()` 返回Integer，未登录拒绝；本次不复制main未提交代码。
2. 将本目录模板复制为 `src/main/java/com/example/sdeam/controller/ReviewAccountController.java`，将ReviewExceptionHandler的assignableTypes改为 `{ReviewController.class, ReviewAccountController.class}`。这是接入正式认证的控制器源码，不是生产认证替身。
3. 用户模块负责人统一配置：仅GET `/api/review/list` permitAll；GET `/mine`、POST `/api/review`、PUT/DELETE `/api/review/{reviewId}` authenticated。保留CSRF保护，不对写接口permitAll。
4. 前端先使用用户模块正式提供的登录/CSRF获取流程；Fetch带 `credentials: 'include'`，写操作发送服务端约定的CSRF请求头。Token端点、Cookie名、header名由用户模块确定，不能猜测为固定名称；登录/退出后按其规则刷新Token。
5. 在独立库/端口完成真实Session/Cookie/CSRF验收：匿名list200、其他四接口401；有登录无/错误Token写请求403；合法Token201/200/204；跨账号操作403；额外userId不改变作者；登出后不能写。

本次未修改任何公共安全代码。用户模块未合并前只允许使用Service显式操作者参数进行内部测试，不通过HTTP接受userId，也不添加临时登录入口。

## 前端联调

详情统计继续读取 `/api/store/products/{productId}` 的reviewCount、recommendedCount、positiveRate；positiveRate=null显示“暂无评价”。评论区独立请求list，不把全部评论塞进详情DTO。切换推荐筛选或排序时回到第1页，recommended省略为全部；按totalPages控制分页。显示用户名、推荐状态、正文、创建/修改时间，不假定服务端永远有评论。

匿名显示登录提示并保留公开列表；登录后请求mine，依据canCreate显示表单，依据canUpdate/canDelete展示自己的操作。未拥有时显示资格提示；退款后仍可显示删除按钮。409时重新获取mine；403/401分别提示资格或登录状态变化。

创建/修改/删除成功后重新请求list、mine和商品详情统计；删除最后一页最后一条后，若页码超出新totalPages则回到最后有效页再查。204不能调用response.json()。网络失败保留输入；避免重复提交。视觉沿用现有Steam设计；本次没有修改前端。

## 文件与复验

新增范围：ReviewController/ReviewExceptionHandler、ReviewService、ReviewMapper接口与XML、ReviewDTO/ReviewPageDTO/MyReviewDTO/ReviewRequest、ReviewModuleTest、scripts/review/verify.py、本目录、独立验收报告；必要更新status/设计索引/决策/日志。

Windows执行 `python scripts/review/verify.py`（需pymysql、已有本地MySQL及缓存Maven依赖）。脚本读取application.yaml连接信息但不打印口令；仅创建随机 `sdeam_review_test_<12位hex>`、载入schema/data、运行离线Maven test、finally删除该临时库。使用MockMvc不监听HTTP端口，测试参数server.port=0。不会执行reset.sql或写共享sdeam。测试报告位于target/review和target/surefire-reports；ReviewModuleTest有库名前缀保护，请勿直接用共享数据库运行它。

Git提交只包含本模块；不合并main，不push。提交记录可在本分支 `git log -1 --oneline` 查看；不要将并行main工作区未提交改动复制进本分支。
