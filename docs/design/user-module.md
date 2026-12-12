# 用户模块后端契约

本任务按2026-12-11用户开发要求实现账户、认证、好友及持久化通知；无前端、管理员系统、Guest Login、交易或评论实现。公共认证与评论集成见 [authentication](authentication.md)，实际验收见 [验收记录](../acceptance/user-module.md)。

## 通用约定

HTTP返回直接DTO，不额外套统一成功包装。JSON字段使用camelCase，时间为数据库本地日期时间字符串。除表单登录，写接口使用application/json。ID均为Integer；操作者一律从SecurityUtils读取。用户名/邮箱按已有MySQL utf8mb4_0900_ai_ci唯一规则比较（包括忽略大小写等既有排序规则），不修改已有用户资料。

除公开接口外必须登录。所有POST/PUT/DELETE包括注册、登录、退出都需要CSRF Token。GET只读。响应不得包含密码哈希；公开账户标识包含 userId、username、nickname。搜索附带 relationStatus，邮箱仅在自己的账户接口返回。

常见失败：400非法业务参数/JSON或参数类型不合法；401未登录、凭据错误或旧会话失效；403无权处理申请、CSRF失败或来源不允许；404用户/申请/自己的消息/好友关系不存在；409用户名邮箱冲突、重复申请或过期状态操作。业务错误结构示例：`{"status":409,"code":"BUSINESS_ERROR","message":"已有待处理申请或已是好友"}`。唯一键冲突code为CONFLICT，安全层code为UNAUTHENTICATED、BAD_CREDENTIALS、SESSION_EXPIRED或FORBIDDEN；客户端优先按HTTP状态处理。非法CORS来源由框架拒绝（403，响应不保证JSON）。数据库故障等未知500不暴露SQL，客户端显示通用错误。

分页参数统一page=1、pageSize=20，page小于1取1，pageSize小于1取20，最大100。响应 `{items,total,page,pageSize,totalPages}`，超出范围items为空。

## 账户接口

| 方法与路径 | 认证 | 请求 | 成功响应 |
| --- | --- | --- | --- |
| GET /api/user/csrf | 公开 | 无 | 200 `{token,headerName}` |
| POST /api/user/register | 公开+CSRF | `{username,email,password,nickname?}` | 201 UserDTO；不登录 |
| POST /api/user/login | 公开+CSRF | 表单username、password | 200 `{message:"登录成功"}`；Cookie更新 |
| POST /api/user/logout | CSRF | 无 | 204；清除会话 |
| GET /api/user/me | 登录 | 无 | 200 UserDTO |
| PUT /api/user/profile | 登录+CSRF | `{email?,nickname?}`，至少提交一项 | 200 UserDTO |
| PUT /api/user/password | 登录+CSRF | `{oldPassword,newPassword}` | 204；重新登录 |
| GET /api/user/search | 登录 | keyword必填，page/pageSize可选 | 200 PageDTO<UserSearchDTO> |

UserDTO：`{userId,username,nickname,email,createdAt}`。PublicUserDTO 为 `{userId,username,nickname}`。

用户名2～20个Unicode字符，不能含@、不能为空、不能有首尾空格，注册后不可修改。邮箱最多254字符，做基本非空、@及域名点格式校验，无验证码。密码至少8字符且UTF-8不超过72字节；按原文哈希，不trim。注册创建user与空cart处于同一事务；现有唯一索引防并发重复。注册成功后仍匿名。注册省略昵称时默认取用户名。昵称去除首尾 Unicode 空白后须为 1～20 个 Unicode 码点，允许同名。profile 只绑定 email 和 nickname，可独立更新，也可在一个事务中一并更新。未提供的字段保持原值，username、userId 和密码由各自的身份或安全规则管理。

修改密码锁定用户行并验证旧密码，生成新BCrypt哈希；当前会话立即销毁，其他已有会话下次请求失效。邮箱改变后用户名仍可登录，新邮箱生效、旧邮箱不再用于登录。添加好友按完整用户名或昵称逐字符匹配，大小写及空格均参与比较。keyword 非空且最多 50 个 UTF-16 代码单元。重名结果同时返回账号和关系状态，发送请求继续使用 userId。登录仍使用用户名或邮箱。

## 好友接口

以下均需要登录；写入还需CSRF。

| 方法与路径 | 请求 | 成功响应 |
| --- | --- | --- |
| POST /api/friend/request | `{receiverId}` | 201 Friendship |
| GET /api/friend/requests | page、pageSize | 200 PageDTO<FriendRequestDTO>，仅收到的 PENDING，附 requesterUsername 和 requesterNickname |
| POST /api/friend/accept | `{friendshipId}` | 204 |
| POST /api/friend/reject | `{friendshipId}` | 204 |
| GET /api/friend/list | page、pageSize | 200 PageDTO<PublicUserDTO> |
| DELETE /api/friend/{friendId} | 对方用户ID | 204 |

Friendship：`{friendshipId,requesterId,receiverId,status,createdAt}`。申请按createdAt、friendshipId倒序，好友按userId升序。

拒绝后可由任意方向重新申请：事务中删除REJECTED关系、插入新ID；旧通知保留为历史但旧friendshipId不能操作新申请。两方向同一用户对只保存一条关系，数据库LEAST/GREATEST生成列+唯一键保证；写操作按较小ID、较大ID依次锁用户行，避免空关系的并发反向申请。状态处理额外使用WHERE status=PENDING的条件更新，重复/过期返回409（已删除ID返回404）。只有接收者可处理；只有ACCEPTED可删除，任意好友方可删除。不实现即时聊天。

申请创建与FRIEND_REQUEST通知、接受申请与FRIEND_ACCEPTED通知各自位于同一事务。拒绝不生成新通知。读取旧通知不会变更好友关系。

## 消息通知接口

以下均登录；写入还需CSRF。

| 方法与路径 | 请求 | 成功响应 |
| --- | --- | --- |
| GET /api/notification/list | page、pageSize | 200 PageDTO<Notification> |
| GET /api/notification/unread-count | 无 | 200 `{unreadCount}` |
| PUT /api/notification/{id}/read | 无 | 204，重复已读仍成功 |
| PUT /api/notification/read-all | 无 | 204，只处理自己的消息 |

Notification：`{notificationId,senderId,senderUsername,senderNickname,receiverId,type,referenceId,content,isRead,createdAt}`，senderId可空。按createdAt、notificationId倒序。仅按当前用户查询及更新；猜测他人ID返回404，不能查询对方的邮箱。无公开创建接口。

type为FRIEND_REQUEST、FRIEND_ACCEPTED、GIFT_RECEIVED；referenceId为对应申请或礼物记录ID，必填，不设多态外键。唯一键(receiverId,type,referenceId)保证同一事件重试只保留一条，保留第一次的内容和已读状态。读取/标记通知不会领取礼物。senderId用于显示来源，创建通知不是授权赠礼；后续交易Service仍须校验身份、好友、支付和礼物归属。

## Vue Fetch联调

```js
let csrf
async function refreshCsrf() {
  const res = await fetch('/api/user/csrf', { credentials: 'include' })
  if (!res.ok) throw new Error('获取CSRF失败')
  csrf = await res.json()
}
await refreshCsrf()
const login = await fetch('/api/user/login', {
  method: 'POST', credentials: 'include',
  headers: { 'Content-Type': 'application/x-www-form-urlencoded', [csrf.headerName]: csrf.token },
  body: new URLSearchParams({ username: 'tester01', password: 'SdeamTest!2026' })
})
if (!login.ok) throw new Error('登录失败')
await refreshCsrf()
const me = await fetch('/api/user/me', { credentials: 'include' }).then(r => r.json())
const update = await fetch('/api/user/profile', {
  method: 'PUT', credentials: 'include',
  headers: { 'Content-Type': 'application/json', [csrf.headerName]: csrf.token },
  body: JSON.stringify({ email: 'new@example.test' })
})
// 退出与改密成功都清理前端身份缓存，并重新取CSRF。
const logout = await fetch('/api/user/logout', {
  method: 'POST', credentials: 'include', headers: { [csrf.headerName]: csrf.token }
})
if (logout.ok) await refreshCsrf()
```

建议继续使用Vite已有/api代理。若浏览器跨源直连，后端CORS_ALLOWED_ORIGINS填精确源并且前端credentials=include；不要混用localhost和127.0.0.1。JSESSIONID为HttpOnly，JS不能读取；浏览器自动携带。401清理身份并进入登录流程；403可提示重新获取CSRF，但不要自动重试购买等非幂等业务。204不能调用response.json()。

HTTPS部署使用prod profile及同源反向代理，Cookie Secure=true、SameSite=Lax；生产CORS列表需显式设置为实际前端来源，不能照搬开发源。当前配置不支持无关站点的跨站Cookie部署。未进行真实生产部署验收。

## 交易及评论模块公共方法

```java
// package com.example.sdeam.security
public static Integer SecurityUtils.getCurrentUserId();
// package com.example.sdeam.service
public boolean FriendService.isFriend(Integer userId, Integer friendId);
public Integer NotificationService.createNotification(
    Integer senderId, Integer receiverId, String type, Integer referenceId, String content);
```

```java
Integer actor = SecurityUtils.getCurrentUserId();
if (!friendService.isFriend(actor, recipientId)) {
    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "只能赠送给好友");
}
// 在交易Service已有的@Transactional方法内，在支付业务写入成功后调用：
Integer notificationId = notificationService.createNotification(
    actor, recipientId, "GIFT_RECEIVED", giftId, "收到一份待领取的礼物");
```

isFriend正确处理双向ACCEPTED关系，参数为空/相同返回false。createNotification使用@Transactional默认REQUIRED，加入调用方事务，不强制开启独立事务；参数ID沿用Integer，返回通知主键，幂等重试返回原主键；事件查询使用当前读，兼容调用方已有事务快照。GIFT_RECEIVED的referenceId必须为稳定、持久化的giftId，不能使用随机请求ID或以多个礼物共享的orderId代替。同一礼物可多次调用，唯一键支持并发去重；调用方事务失败时通知也回滚。内容1～500字符，类型必须为三种预设类型，错误参数400异常，外键错误导致事务失败。

此处仅预留通知能力；礼物领取接口、领取时间、状态及商品归属由后续交易模块负责。其他Service使用该方法需通过注入的Spring Bean调用，以使事务代理生效。

## 数据库及复现

既有库：先备份并核对，再执行一次[004增量](../../sql/migrations/004_user_social.sql)，或从根目录运行 `python scripts/user_module/apply_local.py`。DDL自动提交，若中途失败应检查已建表，不盲目重试或清空数据库。新库：沿用schema.sql → data.sql，schema已包含新表，不再执行004。保留所有商品、用户、交易、评价原始数据；旧80用户格式均为有效BCrypt，无需重建用户或改口令。原用户名/邮箱/cart唯一约束已存在，未重复添加。

`python scripts/user_module/verify.py` 创建独立随机测试库，装载初始化schema/data，完整Maven测试使用该库，Tomcat随机端口；finally只删除本脚本创建的随机库，并比较现有sdeam全表指纹。需要本地MySQL权限、pymysql和可用Maven缓存。当前Windows Wrapper启动异常，脚本使用已有Maven3.10.1并显式指定缓存路径；首次运行需联网补依赖。测试不会清空其他任务的库或固定占用其端口。

## 2026-12-11 前端联调补充（用户已确认）

GET /api/user/search 的条目现为 UserSearchDTO，包含 userId、username、nickname、relationStatus。
relationStatus 为 SELF（当前用户）、FRIEND（已是好友）、REQUEST_SENT（当前用户发出待处理申请）、REQUEST_RECEIVED（当前用户收到待处理申请）、NONE（无有效关系，含已拒绝）。由服务端当前认证用户和数据库关系计算，不接受客户端传入操作者ID。分页和匹配规则见账户接口。邮箱仅在自己的账户接口返回，密码及哈希始终不返回。

GET /api/friend/requests 的条目保留 Friendship 已有全部字段，附 requesterUsername 和 requesterNickname，响应改用专用FriendRequestDTO。创建申请响应仍为原Friendship；好友列表仍为PublicUserDTO。仅增加只读字段，不改变写请求、表结构、鉴权、事务及错误规则。按当前课程规模逐条查询，最多100条；后续确有性能需要再批量查询。

前端、真实浏览器及Cookie/CSRF验收见[本轮记录](../acceptance/frontend-user-review/README.md)。
