# 前端技术与落地边界

当前实现：Vue 3 + Vite + JavaScript + Vue Router（hash路由）+ Fetch；沿用现有依赖，package-lock锁定安装结果。Markdown使用marked与DOMPurify，禁用内容中的图片、脚本、表单和样式。没有引入组件库或状态管理框架。

- /、/search、/products/:id分别为首页、搜索和详情；其他路径显示不存在。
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
