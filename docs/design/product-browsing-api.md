# 商品浏览模块接口契约（待审核）

版本：V0.1；编写日期：2026-12-07（北京时间）；状态：**待用户审核，尚未作为前后端实现依据**。

## 1. 依据、范围与确认边界

- 接口路径、方法和职责沿用 [接口汇总](../开发文档/接口汇总.xlsx) 的“接口清单”编号 6～9（第 9～12 行）；该表明确说明请求与响应字段仍待详细设计。
- 数据依据为 [实体设计](entities.md) 及其指向的 23 个 Java Entity。本次未发现建表 SQL、DTO、Mapper 或业务 Controller，未连接数据库；以下是依据实体关系制定的接口设计，不能视为对实际数据库表结构的核验。
- 页面依据为已由用户本次确认的 [前端设计](frontend/README.md)：首页、搜索、Game/DLC/Bundle 详情及其组件。视觉稿中的商品、金额、评测均为演示信息，不是接口中的真实记录。
- 本文只涵盖公开、只读的商品浏览四接口。不扩展购物车写入、登录、购买资格、评测列表或评测发布接口；详情仅提供评测统计。商品信息由 SQL 初始化，不新增管理后台或推荐算法。
- **除既有路径、实体语义及用户已确认规则外，本文提出的字段、响应包装、筛选/排序、分页、舍入、栏目选取与错误码均为待审核建议。** 用户审核后，再据此编写 Mock 和前端；后端由用户独立实现，完成后联调。

## 2. 公共约定

### 2.1 HTTP 与 JSON

四接口均为 `GET`，无请求体，允许匿名访问，不依赖登录态。成功 HTTP 状态为 `200`，响应类型为 `application/json`，编码 UTF-8。请求参数使用 URL query，字符串按 URL 标准编码。

建议本模块统一使用以下响应包装（暂不替其他模块确定返回规范）：

```json
{
  "code": "OK",
  "message": "success",
  "data": {}
}
```

| 字段 | JSON 类型 | 含义 |
| ---- | ---- | ---- |
| code | string | 成功固定 `OK`；失败使用第 7 节错误码 |
| message | string | 成功为 `success`；失败提供可直接展示的中文说明 |
| data | object / array / null | 各接口定义的数据；失败固定 `null` |

不使用 HTTP 200 包装业务失败，不返回实体堆栈、SQL 或数据库连接信息。JSON 字段使用 camelCase。本文列出的字段均返回；没有值时按定义返回 `null` 或 `[]`，不随机省略。

### 2.2 数据类型与空值

| 数据 | 约定 |
| ---- | ---- |
| ID | JSON integer，正整数，对应现有 Java Integer；请求上限 2147483647 |
| 金额 | JSON string，人民币元，非负、固定两位小数，例如 `"149.00"`、`"0.00"`；不含货币符号 |
| discountRate | JSON number，0～1，0.2 表示减价 20%；不传 20 或 80 |
| 日期 | `YYYY-MM-DD` string；无对应日期为 `null`，不附带时间和时区 |
| 布尔 | JSON boolean；query 参数仅接受字面量 `true` / `false` |
| 数组 | 无数据返回 `[]`，不返回 `null`；不包含重复关联项 |
| 图片路径 | string 或 null；建议同源根相对路径（如 `/uploads/games/1/cover.jpg`），也允许 http/https 绝对 URL；不返回本地磁盘路径 |
| 普通文本 | 无内容的可空文本返回 null；名称等必需字段不得为空；前端按文本展示 |
| detailedDescription | Markdown string，空内容为 `""`；前端安全渲染，不直接信任其中的 HTML |

### 2.3 价格与评测统计

- Game、DLC 的 `basePrice` 来自各自实体；Bundle 的 `basePrice` 为固定组成商品的**基础价格之和**，不累加组成商品的折后价，也不按用户拥有情况补差。
- `finalPrice = basePrice × (1 - discountRate)`，建议服务端以 BigDecimal 计算，最终金额按 HALF_UP 保留两位小数；中途不提前舍入。前端使用返回金额展示，不自行重算作为售价。
- Bundle 不嵌套；其组成商品的单独 `finalPrice` 仅用于查看单品，不能用于计算包价格。例如基础价 298.00 + 149.00，自身优惠 0.2，包价 357.60。
- `reviewCount` 为该商品全部合法评测数；`recommendedCount` 为其中 `recommended=true` 的数量。
- `positiveRate` 为百分数 number（0～100），建议 HALF_UP 保留最多两位小数。例：92 表示 92%，不是 0.92。无评测时为 null，前端显示“暂无评价”；有评测且零推荐时为 0。
- 评测统计来自 Review 聚合；不新增实体持久化评分。下架状态与个人拥有情况不能由前端推导购买资格。
- 必要价格或关联数据损坏时返回 500，不把缺失价格转换为免费，不把缺少的游戏详情伪装为 DLC。`status` 仅反映 Product.status，本模块不增加捆绑包可购买性判定。

## 3. 可复用响应对象

以下是接口 DTO 的逻辑结构，不要求使用 Java 继承，也不要求实体增加同名持久化字段。

### 3.1 Tag

| 字段 | 类型 | 含义 / 来源 |
| ---- | ---- | ---- |
| tagId | integer | Tag 主键 |
| name | string | 标签名称 |

### 3.2 Price

| 字段 | 类型 | 含义 |
| ---- | ---- | ---- |
| basePrice | string | 原始基础价；Bundle 为组成基础价合计 |
| discountRate | number | 商品自身优惠比例，来自 Product |
| finalPrice | string | 按第 2.3 节计算的展示售价 |

### 3.3 ReviewSummary

| 字段 | 类型 | 含义 |
| ---- | ---- | ---- |
| reviewCount | integer | 评测总数，≥0 |
| recommendedCount | integer | 推荐数量，0～reviewCount |
| positiveRate | number / null | 推荐百分数，无评测为 null |

### 3.4 ProductSummary（商品摘要）

首页、搜索、详情关联商品列表统一复用该结构，避免相同商品出现多套字段名。

| 字段 | 类型 | 含义 / 来源 |
| ---- | ---- | ---- |
| productId | integer | Product 主键 |
| name | string | Product.name |
| productType | string | `GAME` / `DLC` / `BUNDLE` |
| status | string | `ON_SALE` / `OFF_SALE` |
| coverUrl | string / null | Product.coverUrl |
| shortDescription | string / null | Product.shortDescription，首页摘要用 |
| price | Price object | 基础价、自身折扣与售价 |
| releaseDate | string / null | GAME 来自 Game；DLC、BUNDLE 固定 null，不借用本体日期 |
| tags | Tag[] | GAME 经 GameTag 关联；DLC、BUNDLE 为 []，不虚构标签继承 |
| reviewSummary | ReviewSummary object | 当前商品自身评测统计 |

摘要示例（仅展示 JSON 形状，商品 ID 和统计均为示例）：

```json
{
  "productId": 1,
  "name": "赛博朋克 2077",
  "productType": "GAME",
  "status": "ON_SALE",
  "coverUrl": "/uploads/games/1/cover.jpg",
  "shortDescription": "探索夜之城，书写自己的故事。",
  "price": { "basePrice": "298.00", "discountRate": 0.5, "finalPrice": "149.00" },
  "releaseDate": "2020-12-10",
  "tags": [{ "tagId": 1, "name": "开放世界" }],
  "reviewSummary": { "reviewCount": 100, "recommendedCount": 92, "positiveRate": 92 }
}
```

## 4. 获取商店首页

`GET /api/store/home`（接口清单编号 6），无请求参数。

成功 `data` 为对象，固定包含以下四个数组，每项均为 ProductSummary：

| 字段 | 用途 | 建议上限及选取规则 |
| ---- | ---- | ---- |
| featured | 精选和推荐轮播 | 最多 6 件，productId 升序，作为课程版固定编排，不声称个性化推荐 |
| specialOffers | 特别优惠卡片 | 最多 4 件，discountRate > 0，按优惠比例降序、productId 升序 |
| newReleases | 最新发行栏目 | 最多 6 件，仅 GAME 且发行日期非空、不晚于当天，按日期降序、productId 升序 |
| topRated | 热门好评栏目 | 最多 6 件，仅 reviewCount > 0，按 positiveRate 降序、reviewCount 降序、productId 升序；这里不是销量排行 |

仅选取 ON_SALE 商品；当天按北京时间日期判断。商品不足不补造记录；允许同一商品出现在不同栏目。四数组均为空仍返回 200，前端显示商店暂无商品。首页数量固定，本接口不分页；“浏览全部”进入搜索页。优惠栏目可含三种类型，最新发行仅有游戏，其他栏目可含三种类型。

没有数据时的完整响应示例：

```json
{
  "code": "OK",
  "message": "success",
  "data": { "featured": [], "specialOffers": [], "newReleases": [], "topRated": [] }
}
```

首页标签横带可单独复用标签接口，避免首页和标签接口维护两份标签来源。现有首页“热门商品 / 新品 / 优惠”标签页分别映射 topRated、newReleases、specialOffers。

## 5. 搜索与筛选商品

`GET /api/store/search`（接口清单编号 7）。

### 5.1 请求参数

| 参数 | 类型 | 必填 | 默认值 | 含义及校验 |
| ---- | ---- | ---- | ---- | ---- |
| keyword | string | 否 | 无 | trim 后按商品名称包含匹配，最多 100 个 Unicode 码点；空白视为未传；按普通文本匹配，不把 `%`、`_` 当通配符；英文大小写不敏感，不实现分词 |
| productType | string enum | 否 | 全部 | GAME / DLC / BUNDLE；空字符串非法 |
| tagId | integer | 否 | 全部 | 单个正整数标签 ID；本版不做多标签组合 |
| maxPrice | decimal query string | 否 | 无上限 | 按 finalPrice 筛选，包含边界；0～99999999.99，最多两位小数，不接受指数写法或货币符号；`0` 表示只查免费 |
| discountOnly | boolean query string | 否 | false | true 表示 discountRate > 0；仅接受 true/false |
| sort | string enum | 否 | relevance | 排序规则见下表 |
| page | integer | 否 | 1 | 页码从 1 开始；1～2147483647 |
| pageSize | integer | 否 | 12 | 每页 1～50 条，包含边界 |

除 keyword 空白外，已传空值、重复同名参数、非法类型/范围/枚举均返回 400；未知参数忽略，不新增筛选行为。数字整型参数只接受十进制数字串，不接受小数、正负号和指数。未传与传 `0` 不混淆。多个条件按 AND 组合。标签不存在或筛选无匹配均返回 200 空页。

标签目前只通过 GameTag 关联 GAME。选择标签后只匹配带该标签的游戏；与 DLC/BUNDLE 类型组合得到空结果，不自动将本体标签复制给 DLC 或包。搜索结果只包含 ON_SALE 商品，不返回下架记录。发行日期晚于当天的已上架 GAME 可被普通搜索找到，但不进入“最新发行”首页栏目；是否可购买留给后续交易规则。

| sort 值 | 规则（按从左到右优先级） |
| ---- | ---- |
| relevance | 有关键词：名称完全相同、名称前缀匹配、其他包含匹配分三组，各组 productId 升序；无关键词：productId 升序 |
| name | 名称升序，productId 升序；建议沿用最终数据库的中文排序规则，Mock 使用 zh-CN 字符串比较，中文细节在联调时按实际数据库核验 |
| price_asc | finalPrice 升序，productId 升序 |
| price_desc | finalPrice 降序，productId 升序 |
| release_desc | releaseDate 降序，null 永远排最后，同日期 productId 升序 |
| rating_desc | positiveRate 降序，null 永远排最后，同好评率 reviewCount 降序、productId 升序 |

金额按数值排序，不能按金额字符串字典序排序；好评率按返回的两位小数口径比较。所有排序有 ID 兜底，减少翻页顺序漂移；不保证数据更新过程中的跨请求快照一致性。

请求示例：

```text
GET /api/store/search?keyword=Cyberpunk&productType=GAME&tagId=1&maxPrice=200.00&discountOnly=true&sort=price_asc&page=1&pageSize=12
```

### 5.2 响应与分页

| data 字段 | 类型 | 含义 |
| ---- | ---- | ---- |
| items | ProductSummary[] | 当前页商品，顺序由 sort 决定 |
| page | integer | 原样返回校验通过的请求页码 |
| pageSize | integer | 原样返回校验通过的每页条数 |
| total | integer | 全部条件筛选后、分页前的商品总数，不是当前页数量 |
| totalPages | integer | ceil(total / pageSize)，total=0 时为 0 |

先筛选、计算 total，再排序、分页。offset=(page−1)×pageSize，后端计算用 long，避免 int 乘法溢出。超出最后一页不报错或自动改页，返回空 items，保留真实 total/totalPages。前端条件变化回到第 1 页，URL 保存搜索条件；总数减少导致越界时，可引导回到第一页。

```json
{
  "code": "OK",
  "message": "success",
  "data": { "items": [], "page": 1, "pageSize": 12, "total": 0, "totalPages": 0 }
}
```

有数据时 items 中每项完整使用第 3.4 节对象；不额外嵌套另一层 data 或分页对象。

## 6. 标签与商品详情

### 6.1 获取标签列表

`GET /api/store/tags`（接口清单编号 8），无请求参数。

成功 data 为 Tag[]，建议返回 Tag 表全部标签，按 tagId 升序；暂未关联在售游戏的标签也保留，筛选时可能得到空结果。不包含标签使用次数或推荐权重，不分页。

```json
{
  "code": "OK",
  "message": "success",
  "data": [{ "tagId": 1, "name": "开放世界" }, { "tagId": 2, "name": "角色扮演" }]
}
```

### 6.2 获取商品详情

`GET /api/products/{productId}`（接口清单编号 9）。路径参数 productId 必填，正整数，最大 2147483647；非数字、0、负数或溢出返回 400。无 query 参数。合法 ID 不存在返回 404；下架商品存在则返回 200 并保留 OFF_SALE 状态，供旧链接访问，前端显示已下架。

成功 data 包含 ProductSummary 全部字段，并增加：

| 字段 | 类型 | 含义 |
| ---- | ---- | ---- |
| detailedDescription | string | Product 的 Markdown 详细介绍；无内容为 "" |
| game | GameDetail object / null | 仅 GAME 非 null，结构见下 |
| dlc | DlcDetail object / null | 仅 DLC 非 null，结构见下 |
| bundle | BundleDetail object / null | 仅 BUNDLE 非 null，结构见下 |
| relatedBundles | ProductSummary[] | GAME/DLC 被哪些在售包直接包含，经 BundleComponent 反查，productId 升序；BUNDLE 返回 []；无关联为 [] |

类型特有对象三者恰好一个非 null；不复制本体属性充当 DLC 自身字段，不为 Bundle 生成虚构发行日期或配置。

#### GameDetail

| 字段 | 类型 | 含义 / 来源 |
| ---- | ---- | ---- |
| developer | string / null | Game.developer |
| publisher | string / null | Game.publisher |
| minimumRequirements | string / null | Game 最低配置完整纯文本，保留换行 |
| recommendedRequirements | string / null | Game 推荐配置完整纯文本，保留换行 |
| screenshots | Screenshot[] | 本游戏截图，按 sortOrder 升序（null 置后）、screenshotId 升序 |
| languages | LanguageSupport[] | 按 languageId 升序 |
| features | Feature[] | 按 featureId 升序；仅介绍功能，不表示本站实现该服务 |
| dlcs | ProductSummary[] | Dlc.gameProductId 等于当前 productId 的在售附加内容，productId 升序 |

Screenshot：`screenshotId: integer`、`imageUrl: string`、`sortOrder: integer|null`。无截图返回 []，前端以封面作占位并说明“暂无截图”，不把封面复制成多张截图。Screenshot 的游戏外键已由当前详情上下文确定，不重复返回。

LanguageSupport：`languageId: integer`、`name: string`、`interfaceSupported: boolean`、`audioSupported: boolean`、`subtitleSupported: boolean`；来源为 GameLanguage + Language；三类支持标记必须有确定真假，不用字符串或勾号替代。

Feature：`featureId: integer`、`name: string`、`iconUrl: string|null`；来源为 GameFeature + Feature。

GAME 完整响应示例（示例无截图/功能，展示相应空数组）：

```json
{
  "code": "OK",
  "message": "success",
  "data": {
    "productId": 1,
    "name": "赛博朋克 2077",
    "productType": "GAME",
    "status": "ON_SALE",
    "coverUrl": "/uploads/games/1/cover.jpg",
    "shortDescription": "探索夜之城，书写自己的故事。",
    "price": { "basePrice": "298.00", "discountRate": 0.5, "finalPrice": "149.00" },
    "releaseDate": "2020-12-10",
    "tags": [{ "tagId": 1, "name": "开放世界" }],
    "reviewSummary": { "reviewCount": 100, "recommendedCount": 92, "positiveRate": 92 },
    "detailedDescription": "## 关于这款游戏\n探索夜之城。",
    "game": {
      "developer": "CD PROJEKT RED",
      "publisher": "CD PROJEKT RED",
      "minimumRequirements": "操作系统：Windows 10 64 位\n其余配置为示例，待数据初始化。",
      "recommendedRequirements": null,
      "screenshots": [],
      "languages": [{ "languageId": 1, "name": "简体中文", "interfaceSupported": true, "audioSupported": true, "subtitleSupported": true }],
      "features": [],
      "dlcs": []
    },
    "dlc": null,
    "bundle": null,
    "relatedBundles": []
  }
}
```

#### DlcDetail

仅包含 `baseGame: ProductSummary`，通过 Dlc.gameProductId 取得本体，哪怕本体下架也返回其摘要。摘要的 productType 必须为 GAME；不递归包含本体详情。顶层 price 来自当前 DLC 的基础价和折扣，reviewSummary 来自当前 DLC 的评测。

前端展示“附加内容 / 所属游戏”与本体详情链接；DLC 没有独立截图、配置、语言、开发/发行商字段。若以后展示本体配置，应另外读取本体详情并标注“本体信息”，不能当作 DLC 独立数据。是否先拥有本体才能购买不在本文决定。

#### BundleDetail

仅包含 `components: ProductSummary[]`，按 componentProductId 升序；由 BundleComponent 获取固定组成，至少一件且只能 GAME/DLC，不能递归嵌套 Bundle。顶层 price 按第 2.3 节求值，components 中的 price 是各单品自身的价格。组成项即使下架仍返回并带状态，以忠实说明包内容；这不构成捆绑包可购买性规则。

示例：包顶层 price 为 `{"basePrice":"447.00","discountRate":0.2,"finalPrice":"357.60"}`，bundle.components 为基础价分别 298.00、149.00 的两件完整摘要。DLC 与 Bundle 的公共字段和响应包装与 GAME 示例相同，仅替换 productType、price、统计及类型对象；非对应类型对象必须为 null。

本体缺失、空包、包嵌套、价格缺失等违反已确认实体关系的初始化错误，返回第 7 节 500，不伪装成空商品或正常空包。relatedBundles、dlcs、components 本版不分页，适用于课程项目的小规模初始化数据；不在底层扩大为递归完整详情。

## 7. 必要异常响应

统一使用 `{"code":"错误码","message":"中文说明","data":null}`，与 HTTP 状态对应。

| HTTP 状态 | code | 触发条件 | message 示例 |
| ---- | ---- | ---- | ---- |
| 400 | INVALID_PARAMETER | 参数格式、范围、枚举非法，或同名 query 参数重复 | page 必须为大于等于 1 的整数 |
| 404 | PRODUCT_NOT_FOUND | 合法 productId 不存在 | 商品不存在 |
| 500 | INTERNAL_ERROR | 服务端未处理异常、数据库故障或关联数据损坏 | 商店暂时无法加载，请稍后重试 |

```json
{
  "code": "INVALID_PARAMETER",
  "message": "maxPrice 必须是 0～99999999.99 之间、最多两位小数的金额",
  "data": null
}
```

无匹配搜索、空栏目、空标签不属于异常。公开 GET 不因匿名访问返回 401 或重定向到登录页。网络中断和前端超时没有服务端 JSON；前端自行显示加载失败并保留条件、提供重试，不自动切换为 Mock 数据。

## 8. 页面映射与 Mock 验收清单

| 页面/场景 | 使用数据与预期行为 |
| ---- | ---- |
| 首页 | 首页四栏目；标签横带调用 tags；每件商品以 productId 进入详情；不增加销量、在线人数等不存在字段 |
| 搜索 | keyword、productType、tagId、maxPrice、discountOnly、sort、page/pageSize 与 URL 同步；筛选变化回第 1 页；全站筛选/排序由接口负责 |
| GAME 详情 | 公共摘要 + game；媒体切换、配置、语言、功能、DLC、相关包、评测统计 |
| DLC 详情 | 公共信息 + dlc.baseGame；不展示空的“独立配置/截图”区 |
| Bundle 详情 | 公共信息 + bundle.components；清楚展示基础价合计、自身优惠、包售价 |
| 购买入口 | 后续购物车模块接入前标记尚未开放；本次不伪造加购成功或已拥有状态 |

审核通过后，Mock 至少覆盖：

1. 三种商品详情、折扣/无折扣/免费、下架详情、缺封面与无截图、无评测与零好评。
2. 关键词含中文/空格/百分号/下划线、类型/标签组合、免费筛选、价格边界、排序同值及 null 排后。
3. 默认页、第二页、最后页不足一页、零结果、越界页；page=0、pageSize=51、非法枚举返回 400。
4. 商品不存在 404、服务端 500、加载中、重试、连续搜索时旧请求不得覆盖新结果。
5. Bundle 价遵守基础价合计，组成单品折扣不叠加；不因个人拥有情况改变展示价格。

Mock 按此契约的 HTTP 路径、参数和响应形状模拟，并显式标记演示数据。后端完成前不能声称联调通过；切换真实接口后失败不能静默回退到 Mock。

## 9. 请审核的主要选择

1. 本模块是否采用 code/message/data 包装，以及金额字符串、价格/评测嵌套对象的字段组织。
2. 单标签筛选、商品名称包含匹配、只设最高价，以及 DLC/Bundle 不继承本体标签的范围。
3. 首页栏目数量及课程版确定性选取方式；无销量数据时使用热门好评栏目。
4. 1 起始分页、每页默认 12/上限 50、越界空页及六种排序。
5. 金额 HALF_UP 两位、好评率百分数两位、下架详情可访问及上述必要错误码。

审核结论尚未填写。若需改动，先修订本文再统一开展 Mock 前端和后端实现，避免两边使用不同假设。
