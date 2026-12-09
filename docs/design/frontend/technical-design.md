# 前端技术与落地边界

2026-12-07 用户确认 Vue 3 + Vite + JavaScript + Vue Router + 原生 Fetch，见 [DEC-006](../../decisions/decisions.md)，替代下表的待确认状态；具体依赖版本尚未批准。表格保留初始技术建议背景。

搜索和详情分别按[商品浏览契约V0.5](../product-browsing-api.md)第5、6节对接；详情代码已手动编写、尚待完整测试，首页三栏目及DTO已确认（契约第4节），特惠门槛/数量和最新发行数量待确认。frontend/为不完整草稿，未完成可运行页面或联调；本次仅同步文档，不修改前后端代码。

| 项目 | 状态 | 建议及成本 |
| ---- | ---- | ---- |
| Vue | 已确认 | 后续用公共组件维持一致性 |
| Vue 3 | 推荐，待确认 | 配合当前Vue生态；需学习组合式API |
| Vite | 推荐，待确认 | 方便本地开发与构建；不在本轮创建配置 |
| HTML / CSS | 基础实现方向 | CSS变量对应视觉tokens，Flex/Grid布局，全局基础样式+组件局部样式 |
| JavaScript / TypeScript | 待确认 | 课程项目可先JS；TS增加类型检查也增加学习成本 |
| Vue Router | 待确认 | 六页导航适合路由，但路径需后续讨论 |
| Pinia | 按需决定 | 先确认登录/购物车共享状态需求，不为设计图默认安装 |
| Fetch / Axios | 待确认 | Fetch少依赖；Axios便于集中拦截，两者择一即可 |
| Element Plus / Tailwind / Sass | 未选择 | 自带外观可能增加Steam复刻成本；必要时再比较 |

组件拆分依据只维护在 [组件规范](components.md)。2026-12-09 已确认的搜索条件与排序见[商品浏览契约第5.1节](../product-browsing-api.md#51-已确认的搜索条件与排序)，搜索响应与分页以契约第5.3节为准（直接返回分页 DTO，每页默认20、上限100）；其他接口待审核，本轮不继续前端实现。设计源文件位于sources，仅服务制图，非正式项目源码。

商品浏览采用直接DTO序列化：搜索是ProductSearchResultDTO，详情是ProductDetailDTO及专属对象组合，详情不使用Java继承；首页FeaturedItemDTO/NewReleaseItemDTO继承搜索摘要，不使用code/message/data包装或price/reviewSummary嵌套；金额不强制字符串。详情新路径、精确字段及JSON示例见[契约第6节](../product-browsing-api.md#6-标签与商品详情)，错误体按实际Spring配置，不假定固定message。frontend/src/api/store.js的旧路径与catalog.js的旧查询参数待同步，本轮不改代码。登录/CSRF、购物车、赠送及支付仍按原决策另行确认。

静态制图复现：Python 3、Pillow、Microsoft YaHei字体，运行 `python docs/design/frontend/sources/render_mockups.py`。assets目录已随设计保留，复现不需要联网。`fetch_assets.py`只负责重新下载参考素材，不是必需步骤。SVG图片嵌入文件内，PNG为跨平台视觉验收依据；SVG换字体可能产生轻微文本位置差异。
