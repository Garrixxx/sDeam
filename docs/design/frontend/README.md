# sDeam 前端设计

本目录保存 Steam 风格的视觉规范和静态页面效果图。用户于 2026-12-07 明确说明视觉已经确定，本次商品浏览沿用现有规范与图稿；图稿不确认尚未确定的业务或接口字段。文件中的“初稿/待审”用语保留原制图阶段背景，以本入口的当前说明为准。

当前 [商品浏览接口契约V0.6](../product-browsing-api.md) 第5节维护搜索及后端分页，第6节维护已确认的组合式详情DTO。详情调用统一为 /api/store/products/{productId}，直接读取DTO顶层价格/评价及game/dlc/bundle，不使用data、price、reviewSummary包装。搜索历史测试已通过；正常新目录详情HTTP验证已通过，边界问题见契约第10节，前端现已完成真实联调，见[验收记录](../../acceptance/store/README.md)。首页三栏目及DTO已确认（契约第4节），精选最多6、特惠优惠比例至少30%最多4、最新发行最多6已确认。技术方案见 [技术设计](technical-design.md)。

购物车、礼物、支付与确认页采用本次用户提供的六张参考图。页面流程及实测截图见[交易设计](../transaction-module.md)和[验收](../../acceptance/transaction/README.md)。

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

## 当前实现与资料边界

搜索及详情分别按契约第5、6节对接，前端已同步详情路径与组合DTO；首页按第4节的人工推荐、特惠和最新发行对接，待定参数另行确认。当前接口概要见 [接口汇总](../../开发文档/接口汇总.xlsx)，与最新路径/DTO冲突时以契约为准，旧报告与用例图缺失不阻塞本模块。原制图与响应式实测限制仍保留，详见参考研究；正式媒体已复用真实目录本地资源。

Vue 3 / Vite / JavaScript / Vue Router / Fetch 已确认。搜索读取items/total/page/pageSize/totalPages；详情价格使用originalPrice、discountRate、finalPrice，评价统计在顶层，日期、标签等在game内。语言只展示game.languages的名称列表，不制作界面/音频/字幕三列表格。关联商品只使用六字段摘要，不能假定含status或类型。其他模块规则不由本轮视觉决定。

首页仅保留 featured、specialOffers、newReleases；取消独立热门好评。推荐轮播使用当天在售人工排期并保留sort_order顺序，可展示三类商品；评价无记录显示“暂无评价”。featured为空时显示“今日暂无推荐”，不补随机商品。最新发行展示日期及标签，具体字段见契约第4节。现有静态图继续作为视觉参考，旧栏目和卡片数量不构成当前业务规则。

本轮交付：首页、搜索、三类详情已可运行；使用现有颜色、940px桌面主区、双导航和616/308详情布局。取消图稿中过时栏目、类型/特惠筛选、语言三列及未实现的业务入口。运行和构建见[frontend/README](../../../frontend/README.md)，截图见[验收](../../acceptance/store/README.md)。

2026-12-11按用户大窗口反馈微调：桌面主区现1120px、正文16px，沿用配色与信息层次。最新参数见visual-guidelines，实际复核见[记录](../../acceptance/store/review-2026-12-11.md)。
