# 前端技术与落地边界

2026-12-07 用户确认 Vue 3 + Vite + JavaScript + Vue Router + 原生 Fetch，见 [DEC-006](../../decisions/decisions.md)，替代下表的待确认状态；具体依赖版本尚未批准。表格保留初始技术建议背景。

当前先审核 [商品浏览接口契约](../product-browsing-api.md)，审核后再按契约使用 Mock 开发前端，搜索后端由用户实现基础代码、助手按授权补齐，搜索对接以第 5 节为准；其他接口仍按原分工，之后联调。早期创建的 frontend/ 草稿已停止开发，尚不完整、不可运行，依赖安装已中止；删除被自动审批拒绝，暂保留等待明确处理授权。未开展 Mock 页面开发、验收或联调。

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

接口实施前核对：登录与会话/CSRF（DEC-002）、商品聚合字段、分页筛选、评测聚合、统一错误返回、购物车校验、赠送与支付。当前Java实体不等于HTTP响应模型，也不应由视觉稿倒逼实体新增不必要字段。

静态制图复现：Python 3、Pillow、Microsoft YaHei字体，运行 `python docs/design/frontend/sources/render_mockups.py`。assets目录已随设计保留，复现不需要联网。`fetch_assets.py`只负责重新下载参考素材，不是必需步骤。SVG图片嵌入文件内，PNG为跨平台视觉验收依据；SVG换字体可能产生轻微文本位置差异。
