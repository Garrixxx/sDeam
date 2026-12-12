# 前端技术与落地边界

当前实现：Vue 3 + Vite + JavaScript + Vue Router（hash路由）+ Fetch；沿用现有依赖，package-lock锁定安装结果。Markdown使用marked与DOMPurify，禁用内容中的图片、脚本、表单和样式。没有引入组件库或状态管理框架。

- 商店使用 /、/search、/products/:id。交易使用 /cart、/gift-options、/payment-method、/checkout、/orders、/orders/:id、/library、/library/:id 和 /gifts，均经过登录路由守卫。待支付订单详情支持支付与取消。交易页面使用顶部导航，游戏库列表只显示名称、入库时间和游戏的游玩时间，退款资格和操作位于拥有详情。
- Fetch直接读取DTO，15秒超时；useResource取消旧请求并检查请求身份，避免连续搜索覆盖。真实失败显示错误与重试，没有Mock运行分支。
- 搜索使用URL作为已应用条件来源，草稿表单由URL恢复；提交价格、修改标签或排序时回第1页。标签传tagIds=1,2，pageSize默认20并接受上限100。
  前端在两个价格均有效且最低价高于最高价时交换上下限，用于请求及提交后的URL，并同步输入框；即使交换后URL未变也更新回显。直接打开反向价格URL时，输入框与请求按交换后的范围处理，URL在提交时同步。后端继续保留价格规范化逻辑。
- 图片使用coverUrl/imageUrl/iconUrl原路径；Spring Boot默认映射src/main/resources/static，Vite代理/api和/uploads。无需修改数据库图片路径或开放全局CORS。
- 首页轮播6秒切换，悬停、键盘焦点、页面隐藏及减少动效偏好时暂停；跨北京时间日期重新加载。摘要没有字段时不额外编造简介/标签/评测。
- 搜索六字段摘要不显示类型/评测；最新发行只显示返回的日期和前4个标签，全部标签可在详情查看。语言只显示名称。
- 保留设计tokens及940px主区，窄屏收为单栏；筛选区在窄屏放到结果上方且标签列表可滚动，未建立新页面。

启动、测试和验收见[前端说明](../../../frontend/README.md)及[实际验收](../../acceptance/store/README.md)。认证、交易、实际评测列表不在本轮实现。

静态制图复现：Python 3、Pillow、Microsoft YaHei字体，运行 `python docs/design/frontend/sources/render_mockups.py`。assets目录已随设计保留，复现不需要联网。`fetch_assets.py`只负责重新下载参考素材，不是必需步骤。SVG图片嵌入文件内，PNG为跨平台视觉验收依据；SVG换字体可能产生轻微文本位置差异。

2026-12-11：桌面宽度与字号以最新visual-guidelines和style.css尾部调整为准；非Game详情明确封面并提示查看本体/组成游戏截图。无需新增截图字段或额外详情请求。

## 用户、好友、通知与评论前端（2026-12-11）

- 增加/login、/register、/account、/friends、/notifications；后三者路由守卫在每次进入时向/api/user/me确认身份。初始化也查询me。服务器故障显示无法验证状态，401清理身份并保留站内redirect；redirect经过本地路径检查，登录后恢复原路由。状态在Vue reactive单例，无localStorage认证资料。
- api/http.js统一GET/POST/PUT/DELETE、query、JSON、表单、15秒超时、Cookie和错误。登录采用username/password表单；204不解析JSON。写前懒加载csrf；登录、退出、改密后丢弃旧Token并重新获取。403丢弃Token、显示原错误，下次用户操作获取新Token；不自动重放写请求。401才清理认证，400/403/404/409不等同退出，500使用通用提示。
- auth.js单例管理身份和未读数；可见且已登录时使用一个30秒setTimeout链，隐藏、退出或401时清理定时器。旧身份请求有generation检查，不把已退出用户的迟到响应恢复为登录状态。浏览器管理HttpOnly Session Cookie。
- 好友搜索直接显示服务端relationStatus，处理后刷新好友、申请和当前搜索结果；收到的申请显示requesterUsername。消息通知只提供到当前申请列表的链接，历史通知不放接受/拒绝按钮；礼物只说明未来入口，无领取API。
- ReviewSection独立查询公开列表及登录后的mine。正文纯文本，按Unicode码点验证1～2000字符。创建/修改依赖canCreate/canUpdate，删除依赖canDelete；后端仍逐次检查权限。成功重查mine/list及商品详情统计；详情仅更新统计，避免整页卸载丢失筛选。筛选排序回第一页，越界页回到最后有效页。
- 新页面复用原有颜色和1120px桌面布局；登录沿用620px表单和蓝色主按钮。桌面/手机实际截图及测试入口见[验收](../../acceptance/frontend-user-review/README.md)。
