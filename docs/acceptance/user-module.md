# 用户模块实际验收（2026-12-11）

最终17:38:16 Maven BUILD SUCCESS：24项，Failures=0、Errors=0、Skipped=0。包括原有13项、公共身份契约1项及用户模块10个综合场景。命令入口：`python scripts/user_module/verify.py`。报告本地位于target/user-module/maven-test.log、result.json及target/surefire-reports（被Git忽略）。

## 实际运行范围

- 真实MySQL独立随机库sdeam_auth_test_*，从schema/data初始化；真实嵌入式Tomcat随机端口，通过Java HttpClient+CookieManager访问，经过生产Security过滤链/Controller/Service/Mapper XML；没有模拟认证成功。
- 正常注册、重复/并发注册、用户名/邮箱/密码非法参数、UTF-8 72字节边界；自动建cart；触发器故障证明cart失败时user回滚。
- 用户名/邮箱/既有{bcrypt}测试用户登录，错误密码和不存在用户；Session ID更新、Cookie保持、退出限制、HttpOnly/SameSite属性及容器30分钟配置。
- 邮箱修改和唯一冲突、用户名不变；旧密码错误及正常改密，当前及另一个已登录会话失效，新密码可登录。
- CSRF缺失403、认证401；凭据CORS正确源允许/错误源拒绝；匿名商品home/search/tags及详情均200，未明确开放业务匿名401。
- 好友自己/不存在/重复/反向申请、非接收者处理、接受/拒绝/删除、双向列表及isFriend；拒绝后新申请ID和旧ID失效；HTTP路径与业务层均覆盖。
- 4个并发正反向申请仅1成功，2个并发接受仅1成功；数据库直接重复插入被唯一约束拒绝。申请/接受故障时事务连同通知回滚。
- 自动通知、倒序列表与分页、未读计数、重复标记已读及全部已读；他人通知更新404、列表不能读取他人的消息；搜索结果不含邮箱/密码。
- 稳定事件键重复及4个并发GIFT_RECEIVED调用返回相同通知ID；调用方事务回滚通知也回滚；另验证调用方已有一致性快照时，仍能返回并发提交的同一事件主键（事件读取使用FOR UPDATE当前读）。不创建礼物/订单，不测试领取业务。
- 公共SecurityUtils的Integer身份及未认证明确异常测试；Review路由权限已配置，实际Review Controller由另一任务负责，未声称已完成评论业务联调。

## 数据保护与迁移

17:30:43已应用004至本地sdeam：24→26表；80个用户哈希格式检查通过，无需重置密码；原24表结构与数据SHA256指纹完全一致，新2表为空。完整私有备份：target/user-module/before-user-module-20261211-173043.sql.gz。报告：target/user-module/migration-result.json。未修改商品、标签、媒体、评价或交易数据，未执行reset。

最终测试前后现有26表指纹相同；测试finally只删除自己随机创建的库。未占用18080/5173等其他任务端口，未清空其他开发库。

## 限制及交付状态

未实测等待30分钟后的过期，仅检查实际Tomcat超时配置30分钟；未做浏览器Vue登录联调、HTTPS生产部署/跨站Cookie或大规模压力测试。小规模并发已实际执行。没有新增前端或Review代码，既有价格筛选并发任务修改保留。Maven Wrapper本机脚本异常，使用已有Maven3.10.1及显式缓存路径，已获准补充Security依赖。

公共认证提交1b7adb3已形成，未push；其后好友/通知及交付文档在工作区，公共文件不自动合并到评论分支。修改文件清单见[清单](user-module-files.txt)。接口及学习说明见[认证](../design/authentication.md)、[用户模块契约](../design/user-module.md)。
