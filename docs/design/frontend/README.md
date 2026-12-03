# sDeam 前端设计初稿

本目录交付 Steam 风格的视觉规范和静态页面效果图，供用户审查与后续Vue开发参考。用户确认前，除已明确的Vue及视觉方向外，具体参数、交互和页面设计均为初稿，不自动升级为正式规范。本轮没有前端工程或业务实现。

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

## 审查优先项与待补资料

先审首页与搜索的密度、详情双栏及购买面板，再审登录/购物车/库。请核定参数与组件状态后再开始页面实现。现有接口报告与用例图原件当前缺失，尚未按原件复核；浏览器访问Steam审批连接中断，仅完成公开内容与历史截图参考，未完成现场DOM/CSS/交互及响应式实测。详情图复用宣传图裁切，正式媒体资源仍需补齐。

需后续确认：Vue版本/构建工具/语言；认证；赠送/支付/退款剩余规则；DLC购买门槛；筛选排序与聚合响应字段。业务规则以 [实体设计](../entities.md) 和已确认决策为准，效果图不新增业务规则。
