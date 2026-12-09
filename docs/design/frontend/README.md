# sDeam 前端设计

本目录保存 Steam 风格的视觉规范和静态页面效果图。用户于 2026-12-07 明确说明视觉已经确定，本次商品浏览沿用现有规范与图稿；图稿不确认尚未确定的业务或接口字段。文件中的“初稿/待审”用语保留原制图阶段背景，以本入口的当前说明为准。

当前 [商品浏览接口契约](../product-browsing-api.md) 的搜索条件与排序已于 2026-12-09 确认；响应、分页等其他方案仍待审核，不能视为整体获批。后端已有基础查询代码，排序尚未实现（含已规划的好评率排序），本次不修改业务代码或宣称联调通过。前端技术方案见 [技术设计](technical-design.md)。

## 阅读顺序

1. [参考研究与素材边界](references/README.md)：看了什么、核实到什么、实际限制。
2. [基础视觉规范](visual-guidelines.md)：唯一的颜色、字体、尺寸、间距、图片与动效参数来源。
3. [公共组件](components.md)、[交互规范](interactions.md)：共用结构和状态。
4. [页面布局与字段映射](page-layouts.md)：六页区域、商品变体、实体来源与待确认接口。
5. [技术设计](technical-design.md)：Vue已确认，其余建议与实现前核对事项。
6. [检查记录](verification.md)。

## 直接查看效果图

| 页面 | PNG（视觉审查依据） | SVG（可编辑源稿） |
| ---- | ---- | ---- |
| 商店首页 | [查看](mockups/store-home.png) | [源稿](mockups/store-home.svg) |
| 商品搜索 | [查看](mockups/search-results.png) | [源稿](mockups/search-results.svg) |
| 游戏详情 | [查看](mockups/game-detail.png) | [源稿](mockups/game-detail.svg) |
| 购物车 | [查看](mockups/shopping-cart.png) | [源稿](mockups/shopping-cart.svg) |
| 登录 | [查看](mockups/login.png) | [源稿](mockups/login.svg) |
| 游戏库 | [查看](mockups/game-library.png) | [源稿](mockups/game-library.svg) |
| 组件状态与DLC/Bundle附图 | [查看](mockups/component-states.png) | [源稿](mockups/component-states.svg) |

全部为1440px宽中文静态稿，不可点击。图稿源程序见 [render_mockups.py](sources/render_mockups.py)；用于复现设计，不属于正式前端。商品图片、金额、评测与账户为明确标注的演示素材和数据。

## 当前实施顺序与资料边界

商品浏览先审详细契约，再开发首页、搜索与详情。当前接口概要已补充至 [接口汇总](../../开发文档/接口汇总.xlsx)，旧报告与用例图缺失不再阻塞本模块契约制定。原制图时浏览器现场比对与响应式实测的限制仍保留，详见参考研究。详情图复用宣传图裁切，正式媒体资源仍需补齐。

Vue 3 / Vite / JavaScript / Vue Router / Fetch 已由用户确认。搜索条件和排序以契约第5.1节为准，不再沿用图稿中的相关性/名称候选；聚合响应字段等继续待审，其他模块规则不由本轮视觉或契约决定。业务规则以 [实体设计](../entities.md)、当前接口汇总和已确认决策为准。
