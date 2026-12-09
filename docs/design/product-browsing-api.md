# 商品浏览模块接口契约（搜索已实现，其余接口草案待审核）

版本：V0.3；修订日期：2026-12-09（北京时间）。**第 5 节是当前搜索真实契约，优先于第 2、3、7 节旧草案中的包装、金额与错误对象建议；首页、标签响应建议及详情仍待审核。**

## 1. 依据、范围与确认边界

- 接口路径、方法和职责沿用 [接口汇总](../开发文档/接口汇总.xlsx) 的“接口清单”编号 6～9（第 9～12 行）；该表明确说明请求与响应字段仍待详细设计。
- 数据依据为 [实体设计](entities.md) 及其指向的 23 个 Java Entity、[schema.sql](../../sql/schema.sql)。当前已有商品 Controller、Service、DTO 和 Mapper；搜索实现及验证入口见第 5、10 节，其余接口不因本次开发视为已实现。
- 页面依据为已由用户本次确认的 [前端设计](frontend/README.md)：首页、搜索、Game/DLC/Bundle 详情及其组件。视觉稿中的商品、金额、评测均为演示信息，不是接口中的真实记录。
- 本文只涵盖公开、只读的商品浏览四接口。不扩展购物车写入、登录、购买资格、评测列表或评测发布接口；详情仅提供评测统计。商品信息由 SQL 初始化，不新增管理后台或推荐算法。
- **第 5.1 节以用户 2026-12-09 的搜索约定为准，替代旧版的单标签、仅最高价、六种排序及非法 sort 返回 400 的方案。** 后续任务要求保留现有搜索 DTO、分页及舍入并扩展三类商品，第 5 节据此更新；其余接口草案不因此获批。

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

## 5. 搜索与筛选商品（当前实现）

`GET /api/store/search`，匿名 GET，无请求体；成功 HTTP 200，直接返回 ProductSearchResultDTO，**没有 code/message/data 包装**。

### 5.1 已确认的搜索条件与排序

| 参数 | Java 类型 | 必填 | 默认及处理 |
| ---- | ---- | ---- | ---- |
| keyword | String | 否 | trim 后名称 LIKE 模糊匹配；未传、空串或全空格不限名称 |
| minPrice | BigDecimal | 否 | 实际售价下限，包含边界；负数归零 |
| maxPrice | BigDecimal | 否 | 实际售价上限，包含边界；负数归零；0 有效 |
| tagIds | List<Integer> | 否 | 如 `tagIds=1,3`，也支持 `tagIds=1&tagIds=3`；未选不限；多标签 AND；重复不改变结果 |
| sort | String | 否 | 下表四个值；未传、空串、其他值均按 productId 升序 |
| page | Integer | 否 | 默认 1；小于 1 修正为 1 |
| pageSize | Integer | 否 | 默认 20；小于 1 修正为 20；超过 100 修正为 100 |

价格先负数归零，再在 minPrice > maxPrice 时交换。名称、价格和标签条件按 AND 组合，只返回 ON_SALE 商品。价格不增加两位小数输入限制。数字或标签元素无法转换时 HTTP 400；分页超过 Integer 范围也为 400。空数字参数由 Spring 绑定为 null，使用对应默认值或不限价格。错误体沿用 Spring 默认处理，没有第 7 节的统一包装。

标签只通过 GameTag 关联 GAME；选择标签后 DLC、Bundle 不匹配，不继承本体或组成商品标签。三类商品统一参与不带标签的名称、售价、排序、分页及总数查询。没有 productType、discountOnly 等额外筛选参数。

| sort | 从左到右的排序规则 |
| ---- | ---- |
| price_asc | 四舍五入后的 finalPrice 升序，productId 升序 |
| price_desc | 四舍五入后的 finalPrice 降序，productId 升序 |
| release_desc | 无日期最后，发行日期降序，productId 升序 |
| rating_desc | 无评测最后，好评率降序，productId 升序 |
| 其他情况 | productId 升序 |

只有 Game 有 release_date，DLC、Bundle 不继承日期。好评率 = 推荐数 / 全部评测数；SQL 对 recommended 的 0/1 值使用高精度十进制 AVG 等价计算，不先舍入为两位百分数。无评测为 null，全不推荐为 0；仅为排序内部值，不增加 DTO 字段或持久化列。排序使用固定 choose 分支，在分页之前执行，不拼接 sort 输入。

关键词保持现有 LIKE 语义：`%`、`_` 是通配符，不做转义；大小写由数据库排序规则决定。关键词长度、标签空元素、重复同名标量参数等未增加独立业务校验，不作为额外稳定契约。

### 5.2 三类商品价格及 SQL 原理

- Game.originalPrice = game.base_price；DLC.originalPrice = dlc.base_price。
- Bundle.originalPrice = 固定组成 Game/DLC 的 base_price 之和，不使用单品折扣，不按拥有情况补差，不嵌套 Bundle。
- 统一 `finalPrice = ROUND(originalPrice * (1 - discountRate), 2)`，折扣来自当前商品的 product.discount_rate；保留现有 MySQL DECIMAL 四舍五入及 Java BigDecimal 映射。
- 例如 Game 基础价 100、自身折扣 0.2，DLC 基础价 40、自身折扣 0.5，包自身折扣 0.1，则包基础价 140、售价 126，而非 (80+20)×0.9。
- `productPrices` 用 UNION ALL 合并三类价格来源；Bundle 先 GROUP BY 商品 ID 求和，一包一行，再关联公共 Product。各类型分支受 product_type 限定。
- `searchConditions` 同时供 countProducts 和 searchProducts include，保证类型、在售、名称、价格及标签口径一致；标签逐项子查询，不连接明细展开商品行。
- rating_desc 时相关聚合子查询按当前 product_id 求一个 AVG，其他排序不计算评测。不连接评测明细，因此不会增加商品行数或影响 count。
- 数据约束前提见 [实体设计](entities.md)。空包、嵌套包或组成基础价缺失的异常包不进入价格源，不以零价展示。本接口没有新增完整性诊断或专门的 500 包装，初始化诊断参考 data.sql。

### 5.3 完整响应与分页

| 字段 | JSON 类型 | 含义 |
| ---- | ---- | ---- |
| items | array | 当前页 ProductSearchItemDTO；无结果为 [] |
| total | integer（Java Long） | 全部条件下、分页前的商品总数 |
| page | integer | 处理后的请求页码 |
| pageSize | integer | 处理后的每页数量 |
| totalPages | integer（Java Long） | ceil(total/pageSize)，total=0 时为 0 |
| items[].productId | integer | 商品 ID |
| items[].name | string | 商品名称 |
| items[].coverUrl | string | 商品封面路径 |
| items[].originalPrice | number | 基础价（包为合计基础价），BigDecimal 默认 JSON 数字 |
| items[].discountRate | number | 优惠比例，0.2 表示优惠 20% |
| items[].finalPrice | number | 两位小数实际售价，BigDecimal 默认 JSON 数字 |

响应不含 productType、releaseDate、tags 或评测摘要。后续前端若需要类型标记或评测文案，须另行确认扩展接口，不得根据六字段伪造。

Controller 已接入分页，Service 使用 long 计算 `(page-1)*pageSize`，避免 int 乘法溢出；总页数采用商及余数计算，避免加法溢出。Mapper 使用 LIMIT/OFFSET。越界页保留请求页码、真实 total/totalPages，items=[]，不跳回末页。两条查询之间没有新增快照事务，并发增删时总数与列表可能变化。

请求示例（标签 ID 仅作参数示意）：

```text
GET /api/store/search?keyword=游戏&minPrice=0&maxPrice=200&tagIds=1,3&sort=rating_desc&page=1&pageSize=20
```

完整响应形状示例，商品及数字为说明用途，不声明是现有数据库记录：

```json
{
  "items": [
    {
      "productId": 1,
      "name": "示例游戏",
      "coverUrl": "/uploads/products/1/cover.jpg",
      "originalPrice": 100.00,
      "discountRate": 0.2000,
      "finalPrice": 80.00
    }
  ],
  "total": 1,
  "page": 1,
  "pageSize": 20,
  "totalPages": 1
}
```

无匹配的完整响应：

```json
{"items":[],"total":0,"page":1,"pageSize":20,"totalPages":0}
```

### 5.4 验证入口

[ProductSearchTest](../../src/test/java/com/example/sdeam/ProductSearchTest.java) 使用真实 MySQL、生产 Service/Mapper/XML 与 MockMvc 参数绑定及 JSON 序列化；用事务回滚测试数据及原有商品状态修改，不重建数据库。需 application.yaml 数据源可连接。实际测试结果见 [当天日志](../logs/2026-12-09.md)，不代表前端联调或真实浏览器验收。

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

以下错误响应体仍为待审建议，与 HTTP 状态对应。已确认的非数字价格返回 HTTP 400；负价归零、倒置区间交换及不支持的 sort 回退均不属于参数错误。当前未编写统一错误包装。

| HTTP 状态 | code | 触发条件 | message 示例 |
| ---- | ---- | ---- | ---- |
| 400 | INVALID_PARAMETER | minPrice/maxPrice 无法转换为数字；其他参数错误边界仍待审核，不包含不支持的 sort 值 | maxPrice 必须能转换为数字 |
| 404 | PRODUCT_NOT_FOUND | 合法 productId 不存在 | 商品不存在 |
| 500 | INTERNAL_ERROR | 服务端未处理异常、数据库故障或关联数据损坏 | 商店暂时无法加载，请稍后重试 |

```json
{
  "code": "INVALID_PARAMETER",
  "message": "maxPrice 必须能转换为数字",
  "data": null
}
```

无匹配搜索、空栏目、空标签不属于异常。公开 GET 不因匿名访问返回 401 或重定向到登录页。网络中断和前端超时没有服务端 JSON；前端自行显示加载失败并保留条件、提供重试，不自动切换为 Mock 数据。

## 8. 页面映射与 Mock 验收清单

| 页面/场景 | 使用数据与预期行为 |
| ---- | ---- |
| 首页 | 首页四栏目；标签横带调用 tags；每件商品以 productId 进入详情；不增加销量、在线人数等不存在字段 |
| 搜索 | 已确认 keyword、minPrice、maxPrice、tagIds 和单选 sort；修改筛选或排序回第 1 页，全局筛选/排序由后端负责；URL 同步仍为建议，分页响应按第 5 节，额外筛选未实现 |
| GAME 详情 | 公共摘要 + game；媒体切换、配置、语言、功能、DLC、相关包、评测统计 |
| DLC 详情 | 公共信息 + dlc.baseGame；不展示空的“独立配置/截图”区 |
| Bundle 详情 | 公共信息 + bundle.components；清楚展示基础价合计、自身优惠、包售价 |
| 购买入口 | 后续购物车模块接入前标记尚未开放；本次不伪造加购成功或已拥有状态 |

审核通过后，Mock 至少覆盖：

1. 三种商品详情、折扣/无折扣/免费、下架详情、缺封面与无截图、无评测与零好评。
2. 已确认搜索条件：关键词 trim、实际售价上下边界、负价归零后交换倒置区间、非数字价格 400；多标签 AND、无标签、重复标签及仅在售结果。特殊字符匹配和类型筛选等待确认后再验收。
3. 排序覆盖四个支持值、未传/空字符串/不支持值的 ID 默认顺序，同值 ID 升序、无日期/无评价置后；不增加名称或相关性排序。好评率后端已实现，前端仍需独立联调。
4. 分页按第 5 节验收默认页、第二页、末页、零结果、越界页及参数错误；前端切换排序回第一页，不本地重排当前页冒充全局排序。
5. 商品不存在 404、服务端 500、加载中、重试、连续搜索时旧请求不得覆盖新结果。
6. Bundle 价遵守基础价合计，组成单品折扣不叠加；不因个人拥有情况改变展示价格。

Mock 按此契约的 HTTP 路径、参数和响应形状模拟，并显式标记演示数据。后端完成前不能声称联调通过；切换真实接口后失败不能静默回退到 Mock。

## 9. 其余接口待审核选择

首页栏目、详情字段及下架详情访问、标签排序及包装、其他接口金额字符串及错误体继续待审核。搜索采用第 5 节实际实现，不再等待旧版分页 12/50、嵌套价格或 code/message/data 包装的批准；本次没有批准额外类型/优惠筛选。

## 10. 当前接口与前端差异

- 搜索三类商品、四种排序及分页已实现，请求和响应以第 5 节为准。第 2、3、7 节公共对象和包装属于其他接口草案，不能套用于搜索。
- 标签接口仍直接返回 List<Tag>，旧草案包装和排序未落实；本次不修改标签模块。
- 首页和详情没有本次新增实现，对应章节继续是待审核方案。
- 前端草稿仍有 relevance/name、tagId、type 及旧响应读取方式等差异；后续按第 5 节对接搜索。本次不修改前端代码或图稿，不声称已联调。
