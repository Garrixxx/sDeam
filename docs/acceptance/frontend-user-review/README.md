# 用户、社交与评论前端验收

日期：2026-12-11（北京时间）。分支feature/frontend-user-review，独立Worktree；以main的2ec3e0a为基线，集成feature/review的1f3aa9c，合并提交6686ee0。不合并main、不push。

## 交付页面与代码

| 页面或区域 | 实际功能 |
| --- | --- |
| /login、/register | 用户名或邮箱登录、显示/隐藏密码、注册校验、成功/失败提示、站内访问位置恢复 |
| /account | 只读用户名/注册时间、修改邮箱、修改密码并重新登录、退出 |
| /friends | 用户名搜索、服务端关系状态、发送申请、收到申请与申请人用户名、接受/拒绝、好友分页和确认删除 |
| /notifications及全局导航 | 未读数、消息分页、单条/全部已读、当前申请入口、礼物预留说明、30秒可见页面轮询 |
| 商品详情ReviewSection | 后端评价统计、公开列表、分页/筛选/排序、服务端资格、纯文本增删改、统计即时刷新 |
| 公共代码 | http.js请求封装、auth.js认证单例、PageNav分页、validation输入规则、路由保护 |

修改文件完整清单见[files.txt](files.txt)。对应代码集中在frontend/src/api、state、views和components；没有新增前端依赖。

## 实际联调方式与结果

用真实MySQL、嵌入式Tomcat、Vite和本机Chrome；未使用Mock、请求替身或伪造成功。数据库分别使用随机auth/review/ui测试前缀，完整脚本见[scripts/frontend/verify.py](../../../scripts/frontend/verify.py)，运行参数见[前端README](../../../frontend/README.md)。

- 后端：用户/商品等24项、评论11项，全部通过。为满足各模块原有隔离库保护规则，分两次执行，未修改测试中的库保护。
- 前端：3项既有Node测试和Vite生产构建通过。
- [15组浏览器结果及API状态](result.json)：正常/重复注册、用户名/邮箱/错误密码登录、刷新恢复、退出、改邮箱与改密；双账户申请发送/拒绝/重新申请/接受/删除；通知未读/单条/全部/分页与隔离；评论资格、增删改、筛选/排序/分页、纯文本脚本安全、跨用户操作拒绝、资格丧失与统计更新。
- 实等一次30秒未读刷新，退出后观察31秒无未读请求。隐藏页面停止逻辑已实现；没有通过真实切换操作系统前后台单独验收可见性变化。
- 390/768/1440/1920宽度检查登录、注册、详情及已登录账户/好友/通知页，无横向溢出；已实际查看账户、好友、评论与手机登录截图。
- [商品回归](store-regression.json)：首页三栏目、搜索/刷新、标签、排序、分页、价格反向范围、三类详情及媒体切换通过。50个在售详情真实HTTP成功，250张封面/截图真实解码成功。旧下架商品历史缺图仍按原验收记录，不声明已修复。
- 浏览器pageerror为零。网络中400/401/403/404/409均为预期负向用例，不将其计为正常请求失败。
- [整体验证与清理](verification.json)：3个脚本自建测试库全部删除、共享sdeam全表结构/内容指纹一致；一键脚本启动的Java/Vite进程已停止。

Library资格夹具仅写入专用测试库，建立PAID订单、SELF订单项、SUCCESS支付及Library来源，保留所有外键与CHECK，不绕过后端拥有校验。失去资格用例仅删除测试库拥有行以验证既有权限语义，不代表实现退款业务。礼物消息为测试库持久化通知夹具，无领取接口或领取成功声明。

## 认证、Cookie与CSRF

全局身份来自GET /api/user/me，启动及受保护路由重新确认；无localStorage身份或Session ID。Vue reactive单例保存当前页面身份，401清理并引导登录，403仅提示权限或Token问题并清掉旧Token，其他错误不退出。密码修改后后端销毁当前会话，其他旧会话下次请求401，已用两个真实会话验证。

Fetch始终credentials=include；JSESSIONID由浏览器管理。Chrome验证HttpOnly=true、SameSite=Lax、本地HTTP Secure=false，document.cookie读不到JSESSIONID。本地生产以外使用同源Vite代理；另对精确允许的前端源到后端端口进行真实跨源带Cookie请求成功。不配置通配CORS。

CSRF通过GET /api/user/csrf取得token和headerName，所有写接口附带返回的头；登录为表单，其余JSON。登录/退出/改密后丢弃并刷新Token。无Token写请求真实403，合法Token写请求成功。403不自动重放写请求，下次主动操作重新取Token；204不解析JSON。500为通用用户提示，未故意使真实数据库故障来制造500。

## 仅必要的后端接入

按原评论文档模板启用ReviewAccountController，并扩展ReviewExceptionHandler适用范围；身份取正式SecurityUtils。未改安全配置、核心表结构或评论Service规则。

经用户明确确认，搜索增加relationStatus（SELF、FRIEND、REQUEST_SENT、REQUEST_RECEIVED、NONE），收到申请增加requesterUsername。刷新后申请状态真实验证，响应仍不含邮箱或哈希。精确契约见[用户模块](../../design/user-module.md)，原因见DEC-016。

## 截图

- [账户](account.png)
- [好友及服务端关系状态](friends.png)
- [通知分页与礼物说明](notifications.png)
- [评论及统计](reviews.png)
- [手机登录](login-mobile.png)
- [商店回归](store-regression.png)

## 交易预留及尚未验证

礼物通知只展示，明确“已读不等于已领取”；通过当前好友申请列表处理通知，不在历史消息保留可执行接受/拒绝按钮。原购买/购物车按钮继续显示尚未开放；未实现交易、退款、礼物领取、Library生产写入。

Bundle沿用后端按直接商品Library判断的过渡规则，不推断拥有全部组成项即可评包；正式资格仍待交易负责人确认，见评论设计。无完整购买流程，本轮仅验证Game拥有夹具。

未验证HTTPS生产部署及Secure Cookie、实等30分钟自然过期、非Chrome浏览器、大规模并发/压力、真实失控网络的500和超时场景。会话失效已通过改密后旧会话401和删除浏览器Cookie验证，不冒充自然超时验收。

## Git记录

6686ee0集成评论后端；本轮代码与文档提交可用git log查看，提交标题为feat(frontend): integrate accounts social notifications and reviews。独立分支提交，不自动合并或push。
