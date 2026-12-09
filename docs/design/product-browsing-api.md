# 商品浏览模块接口契约

版本：V0.5；修订日期：2026-12-09（北京时间）。搜索与详情按当前 DTO 和本次用户确认方案对接；详情代码已编写、尚待完整测试，首页设计已确认，业务待用户完成。历史测试不代表当前工作区或前端联调通过。

## 1. 依据、范围与确认边界

- 本文为商品浏览接口唯一详细契约；依据用户本次《商品浏览模块设计变更与开发进度同步》及当前 Controller、Service、DTO、Mapper/XML 静态核对。接口汇总与旧报告的冲突部分以本文为准，原件不改。
- 仅涵盖公开只读商品浏览，不扩展购买、认证或用户评测列表；代码问题见第 10 节。开发状态统一见 [status](../status/status.md)，历史验证见 [日志](../logs/2026-12-09.md)。
- Controller 公共路径统一为 `/api/store`，均为 GET，无请求体：

| 路径 | 功能 | 当前代码进度 |
| ---- | ---- | ---- |
| /api/store/tags | 全部标签 | 已实现，历史标签测试记录保留 |
| /api/store/search | 商品搜索 | 已写筛选、排序、三类型和后端分页；历史8个搜索集成测试通过 |
| /api/store/products/{productId} | 商品详情 | DTO、Mapper/XML、Service、Controller 已编写，待完整测试 |
| /api/store/home | 商店首页 | 用户已有DTO和Controller入口；Service缺少对应方法，业务尚未完成 |

详情旧路径 `/api/products/{productId}` 已废弃，不承诺兼容别名；前端旧调用待同步，见第 10 节。本次仅新增推荐实体及数据库脚本，同步设计；不改搜索/详情业务代码、原始表格或静态图稿。

## 2. 公共约定

### 2.1 HTTP 与 JSON

直接返回 DTO（标签为数组），由 Spring Boot/Jackson 序列化；成功 HTTP 200，无 code/message/data 包装，不额外套 data。失败使用 HTTP 状态，暂不引入全局异常处理器或业务错误码包装；具体错误体以当前 Spring Boot 配置为准。

### 2.2 数据类型与空值

| 数据 | Java / JSON 约定 |
| ---- | ---- |
| ID | Integer / JSON integer；详情路径接受正整数，超出 Integer 可转换范围返回400 |
| 金额 | BigDecimal；当前默认 Jackson 输出 JSON number，不强制字符串或固定显示小数位，前端显示时格式化 |
| discountRate | BigDecimal / number，0～1；0.2 表示优惠20% |
| 统计数量 | Long / integer |
| positiveRate | BigDecimal / number 或 null，0～100百分数，不是0～1比例 |
| 日期 | LocalDate，默认日期字符串 YYYY-MM-DD，允许 null；序列化以实际配置为准 |
| 集合 | 无数据返回 []；不适用的 game/dlc/bundle 返回 null |
| 图片/图标 | 访问地址 string，可空时按数据返回 null；不传二进制或本地磁盘路径 |
| 文本 | 依据数据库可空性返回 string/null；详细介绍为 Markdown，前端安全渲染，不擅自把 null 改成空串 |

### 2.3 价格与统计

Game、DLC 的 originalPrice 为自身基础价；Bundle 为固定组成商品基础价之和，不使用组成商品单独折扣、不补差或嵌套。三类型均使用自身折扣：
`finalPrice = ROUND(originalPrice * (1 - discountRate), 2)`。
搜索与详情复用 productPrices；前端按返回价格展示，不自行重算成交价。

详情统计按当前商品 Review 聚合，reviewCount 为总数、recommendedCount 为推荐数，positiveRate 为百分数，SQL 当前 ROUND 到两位；无评价为 0、0、null，前端显示“暂无评价”。搜索好评率排序使用未先舍入的高精度 AVG，搜索摘要不返回统计字段。详情不返回评测正文列表。

## 3. 可复用商品摘要

搜索 items、详情关联商品均复用 ProductSearchItemDTO，不递归查询完整详情。

| 字段 | Java 类型 | JSON 类型 |
| ---- | ---- | ---- |
| productId | Integer | integer |
| name | String | string |
| coverUrl | String | string / null |
| originalPrice | BigDecimal | number |
| discountRate | BigDecimal | number |
| finalPrice | BigDecimal | number |

摘要没有 productType、status、日期、标签或统计字段；前端不能推断这些信息。关联商品价格缺失的当前校验缺口另见第10节，不据此将 null 解释为免费。

## 4. 获取商店首页（设计已确认，业务待用户实现）

`GET /api/store/home`，无请求体，成功直接返回 StoreHomeDTO，不套 data。仅保留三个栏目，取消独立热门好评（topRated）栏目。

| StoreHomeDTO 属性 | Java 类型 | 选取与展示规则 |
| ---- | ---- | ---- |
| featured | List<FeaturedItemDTO> | 人工每日排期；见下文 |
| specialOffers | List<ProductSearchItemDTO> | 先设最低优惠比例，再按优惠金额降序；门槛及数量待确认 |
| newReleases | List<NewReleaseItemDTO> | 已发行且在售的 Game；数量待确认 |

FeaturedItemDTO **继承 ProductSearchItemDTO**，增加 positiveRate（BigDecimal，0～100或null）及 reviewCount（Long）；NewReleaseItemDTO **继承 ProductSearchItemDTO**，增加 releaseDate（LocalDate）及 tags（List<Tag>，tagId/name，无标签为[]）。公共摘要沿用第3节六字段，不额外假定类型、截图或简介。继承用于这两个首页条目，详情仍使用对象组合。

### 4.1 精选与推荐

- 来源为 featured_product 人工推荐表，关联 Product 及价格、Review 聚合；允许 GAME、DLC、BUNDLE。按推荐展示日期等于当天、Product.status=ON_SALE 查询，按 sort_order 升序，不要求位置连续。
- 当天日期按北京时间自然日解释；SQL 模拟数据会话设置 +08:00，后续业务查询须保持同一日期口径，不能混用服务器其他时区。
- 返回公共摘要、positiveRate、reviewCount；评价聚合只按当前商品，避免标签/评价明细 JOIN 导致重复或计数放大。无评价为 null、0。
- 当天没有排期，或排期商品全部下架，返回 featured=[]；不随机补位、不使用用户行为或推荐算法。跨日切换后须重新请求，不把前一天缓存当作当天排期。
- 推荐表只保存 product_id、featured_date、sort_order，联合键、唯一约束及外键详见 [实体设计](entities.md) 与 [schema.sql](../../sql/schema.sql)。暂通过 SQL 维护，无管理后台。

### 4.2 特别优惠与最新发行

特别优惠查询在售商品，计划先按最低 discountRate 筛选，再按优惠金额降序，兼顾优惠比例和实际节省金额。优惠金额 = originalPrice × discountRate；原价沿用第2.3节（Bundle为组成商品基础价合计）。最低优惠比例、展示数量及金额相同时的次级排序仍待确认，不把旧草案的数量当作默认值。

最新发行仅查 ON_SALE 的 GAME，releaseDate非null且不晚于当天；按 releaseDate 降序，同一天按 productId 升序，附带游戏 tags，不把 DLC/Bundle 或未来/未知发行日期商品混入。展示数量待确认。

所有栏目无数据返回[]；空响应形状为 `{"featured":[],"specialOffers":[],"newReleases":[]}`。本轮只实现实体、SQL和同步设计；工作区已有用户编写的首页DTO与Controller入口，不代表首页查询完成，本轮不修改它们。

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

价格先负数归零，再在 minPrice > maxPrice 时交换。名称、价格和标签条件按 AND 组合，只返回 ON_SALE 商品。价格不增加两位小数输入限制。数字或标签元素无法转换时 HTTP 400；分页超过 Integer 范围也为 400。空数字参数由 Spring 绑定为 null，使用对应默认值或不限价格。错误体沿用 Spring 默认处理，具体格式见第 7 节。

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

`GET /api/store/tags`，无参数。直接返回 List<Tag>，无分页、无包装：

```json
[
  {
    "tagId": 1,
    "name": "角色扮演"
  }
]
```

无数据返回 []。当前 TagMapper 查询未写 ORDER BY，不保证标签顺序；是否需要固定顺序仍待确认。

### 6.2 获取商品详情

`GET /api/store/products/{productId}`，Controller 用 @PathVariable 接收 Integer productId，无 query 参数。小于等于0或格式非法为400；合法ID不存在为404；已下架仍可访问，返回真实status。

直接返回 ProductDetailDTO；价格和统计均位于顶层，无 price、reviewSummary 嵌套。使用对象组合，不使用 Java 继承；按 productType 只填 game、dlc、bundle 其中一个，其余为 null。

| ProductDetailDTO 字段 | Java 类型 | JSON / 含义 |
| ---- | ---- | ---- |
| productId | Integer | integer，商品ID |
| name | String | string，名称 |
| productType | String | GAME / DLC / BUNDLE |
| status | String | ON_SALE / OFF_SALE |
| coverUrl | String | string/null，封面地址 |
| shortDescription | String | string/null，简短介绍 |
| detailedDescription | String | string/null，Markdown介绍 |
| originalPrice | BigDecimal | number，原价（Bundle为组成基础价之和） |
| discountRate | BigDecimal | number，自身优惠比例 |
| finalPrice | BigDecimal | number，实际售价 |
| reviewCount | Long | integer，评价总数 |
| recommendedCount | Long | integer，推荐数 |
| positiveRate | BigDecimal | number/null，0～100好评率 |
| game | GameDetailDTO | object/null |
| dlc | DlcDetailDTO | object/null |
| bundle | BundleDetailDTO | object/null |
| relatedBundles | List<ProductSearchItemDTO> | array，在售关联包；BUNDLE为[] |

#### GameDetailDTO

| 字段 | Java 类型 | JSON / 来源 |
| ---- | ---- | ---- |
| releaseDate | LocalDate | 日期字符串/null |
| developer | String | string/null |
| publisher | String | string/null |
| minimumRequirements | String | string/null，完整最低配置文本 |
| recommendedRequirements | String | string/null，完整推荐配置文本 |
| tags | List<Tag> | [{tagId: integer, name: string}]，tagId升序 |
| screenshots | List<GameScreenshot> | [{screenshotId: integer, gameProductId: integer, imageUrl: string, sortOrder: integer/null}]，当前按sort_order、screenshot_id升序 |
| languages | List<LanguageSupportDTO> | [{languageId: integer, name: string}]，languageId升序 |
| features | List<Feature> | [{featureId: integer, name: string, iconUrl: string/null}]，featureId升序 |
| dlcs | List<ProductSearchItemDTO> | 在售DLC摘要，productId升序 |

LanguageSupportDTO **仅有 languageId（Integer）和 name（String）**；不返回 interfaceSupported、audioSupported、subtitleSupported。数据库和 GameLanguage Entity 原字段保留；前端只展示支持语言列表，不做界面/音频/字幕三列表格。截图无数据用封面作前端占位，不伪造截图记录。

#### DlcDetailDTO 与 BundleDetailDTO

| DTO | 字段 | Java / JSON |
| ---- | ---- | ---- |
| DlcDetailDTO | baseGame | ProductSearchItemDTO / object，所属本体即使下架也返回；缺失为异常 |
| BundleDetailDTO | components | List<ProductSearchItemDTO> / array，productId升序，不因组成商品下架而隐藏 |

DLC不借用本体的日期/配置/语言充当自身字段；是否要求拥有本体才能购买不在此决定。关联捆绑包只返回在售商品，GAME/DLC关联包均按productId升序；关联列表不分页，不查询关联商品完整详情。摘要不含status，前端不能把组成商品或本体的展示解释为可购买。

### 6.3 三类详情 JSON 示例

以下均为完整响应形状示例，非运行查询结果；地址和数据用于说明，金额数字的小数展示不构成字符串或精度格式承诺。

GAME：
```json
{
  "productId": 1,
  "name": "示例游戏",
  "productType": "GAME",
  "status": "ON_SALE",
  "coverUrl": "/uploads/products/1/cover.jpg",
  "shortDescription": "简短介绍",
  "detailedDescription": "## 关于商品\n详细介绍。",
  "originalPrice": 100,
  "discountRate": 0.2,
  "finalPrice": 80,
  "reviewCount": 10,
  "recommendedCount": 8,
  "positiveRate": 80,
  "game": {
    "releaseDate": "2020-12-10",
    "developer": "示例开发商",
    "publisher": "示例发行商",
    "minimumRequirements": "最低配置文本",
    "recommendedRequirements": null,
    "tags": [
      {
        "tagId": 1,
        "name": "角色扮演"
      }
    ],
    "screenshots": [
      {
        "screenshotId": 1,
        "gameProductId": 1,
        "imageUrl": "/uploads/products/1/shot.jpg",
        "sortOrder": 1
      }
    ],
    "languages": [
      {
        "languageId": 1,
        "name": "简体中文"
      }
    ],
    "features": [
      {
        "featureId": 1,
        "name": "单人",
        "iconUrl": "/uploads/features/1.png"
      }
    ],
    "dlcs": []
  },
  "dlc": null,
  "bundle": null,
  "relatedBundles": []
}
```

DLC（无评价、本体摘要不递归）：
```json
{
  "productId": 2,
  "name": "示例DLC",
  "productType": "DLC",
  "status": "ON_SALE",
  "coverUrl": "/uploads/products/2/cover.jpg",
  "shortDescription": "简短介绍",
  "detailedDescription": "## 关于商品\n详细介绍。",
  "originalPrice": 40,
  "discountRate": 0.5,
  "finalPrice": 20,
  "reviewCount": 0,
  "recommendedCount": 0,
  "positiveRate": null,
  "game": null,
  "dlc": {
    "baseGame": {
      "productId": 1,
      "name": "示例游戏",
      "coverUrl": "/uploads/products/1/cover.jpg",
      "originalPrice": 100,
      "discountRate": 0.2,
      "finalPrice": 80
    }
  },
  "bundle": null,
  "relatedBundles": []
}
```

BUNDLE（基础价100+40=140，自身优惠10%，售价126）：
```json
{
  "productId": 3,
  "name": "示例捆绑包",
  "productType": "BUNDLE",
  "status": "ON_SALE",
  "coverUrl": "/uploads/products/3/cover.jpg",
  "shortDescription": "简短介绍",
  "detailedDescription": "## 关于商品\n详细介绍。",
  "originalPrice": 140,
  "discountRate": 0.1,
  "finalPrice": 126,
  "reviewCount": 0,
  "recommendedCount": 0,
  "positiveRate": null,
  "game": null,
  "dlc": null,
  "bundle": {
    "components": [
      {
        "productId": 1,
        "name": "示例游戏",
        "coverUrl": "/uploads/products/1/cover.jpg",
        "originalPrice": 100,
        "discountRate": 0.2,
        "finalPrice": 80
      },
      {
        "productId": 2,
        "name": "示例DLC",
        "coverUrl": "/uploads/products/2/cover.jpg",
        "originalPrice": 40,
        "discountRate": 0.5,
        "finalPrice": 20
      }
    ]
  },
  "relatedBundles": []
}
```


### 6.4 后端组装与业务边界

沿用 ProductController、ProductService、ProductMapper 和 ProductMapper.xml。Service先 getBasicDetail，再按productType用switch及Setter组装专属对象；不使用把多个一对多明细全部连接的大型JOIN。

| Mapper 方法 | 职责 |
| ---- | ---- |
| getBasicDetail | 公共信息、productPrices价格、评价聚合 |
| getGameDetail | 游戏专属基础信息 |
| getGameTags / getGameScreenshots | 标签 / 截图 |
| getGameLanguages / getGameFeatures | 支持语言列表 / 功能 |
| getGameDlcs | 游戏的在售DLC |
| getBaseGame | DLC本体，不过滤下架 |
| getBundleComponents | 包组成，不过滤下架 |
| getRelatedBundles | 包含当前商品的在售捆绑包 |

必要价格或关联数据异常应返回500；当前顶层原价、缺失游戏记录及缺失本体已有检查，关联摘要价格缺失等检查尚不完整，见第10节。集合由DTO空列表初始值及MyBatis集合查询提供，无数据为[]。

## 7. 异常约定

| HTTP | 触发条件 |
| ---- | ---- |
| 400 | 详情ID<=0或格式非法/超Integer范围；搜索数字参数无法绑定 |
| 404 | 格式合法但商品不存在 |
| 500 | 价格或必要关联数据异常，未知类型，数据库/服务异常 |

详情业务异常使用 ResponseStatusException；参数转换由Spring处理。暂不引入全局异常处理器，不约定 code/message/data、业务错误码或固定错误JSON字段；前端依据HTTP状态提供提示，不依赖reason/message必定出现在响应中。无搜索结果或越界页为200空items。具体错误响应体需要后续HTTP测试核实。

## 8. 前端对接与待验收场景

- 使用统一 /api/store 路径；搜索读取分页DTO，详情读取顶层价格/统计及对应专属对象，不访问 data.price 或 reviewSummary。
- 首页按第4节读取三个列表，保持人工顺序；featured=[]展示“今日暂无推荐”，不请求随机商品补位。特惠/最新数量未确认，不写死旧图稿卡片数。
- 游戏语言只展示名称列表。关联商品仅有第3节六字段；日期、标签、语言只从详情game读取，不能在搜索行伪造类型/统计。
- 排序单选或下拉，只传约定值，不传SQL字段/语句，不本地重排当前页冒充全局排序；修改筛选/排序回第一页。
- 详情待测试：GAME/DLC/BUNDLE、三者互斥、下架详情/下架本体/组成、在售关联列表、空集合、无评价及零好评、缺价格/必要关联、400/404/500、JSON序列化。
- 搜索测试历史见5.4；补充当前编译检查、详情测试后再联调，不能把静态核对或视觉完成视为验收。真实接口失败不得静默回退Mock；无图/错误/加载状态遵循前端规范。
- 购买及用户评测列表不在本轮实现；不伪造加购成功或已拥有状态。

## 9. 仍需确认的设计

首页特惠门槛与数量、最新发行数量及特惠同金额次级排序、标签列表是否固定排序、是否扩展搜索摘要以展示类型/评价/日期、额外类型/特惠筛选仍待确认。详情路径、组合DTO、简化语言、直接序列化及本次业务规则已确认，不再列为待审。通用交易与认证方案保持原决策状态。

## 10. 当前代码差异及待修复事项（不在本次修复）

| 文件 | 现象与影响 | 建议 |
| ---- | ---- | ---- |
| [ProductController.java](../../src/main/java/com/example/sdeam/controller/ProductController.java) | 已有 /home 方法调用 productService.getStoreHome()，但Service无此方法，当前工程编译阻塞；首页DTO已有用户草稿，不代表查询实现 | 后续由用户完成首页Service后再编译，不在本轮代写首页 |
| [ProductService.java](../../src/main/java/com/example/sdeam/service/ProductService.java)、[ProductMapper.xml](../../src/main/resources/mapper/ProductMapper.xml) | 顶层originalPrice及缺游戏/本体已有异常检查；关联摘要使用LEFT JOIN价格源却未校验originalPrice/finalPrice，损坏的本体/组成/关联包可能以空价格返回，与必要数据异常500要求存在缺口 | 后续补充必要关联价格完整性校验，并用异常数据测试确认，不把null价格当作免费 |
| [frontend/src/api/store.js](../../frontend/src/api/store.js) | getProduct仍调用旧详情路径；注释指向不存在的frontend/store-api.md | 后续改为 /api/store/products/{productId}，契约引用本文件；本轮仅记录 |
| [frontend/src/utils/catalog.js](../../frontend/src/utils/catalog.js) | pageSize=12、单tagId、缺minPrice，保留name/relevance及额外类型/特惠条件 | 后续按第5节同步，不修改已确定后端来迁就草稿 |

当前正常数据下的字段、分层与用户本次方案基本一致；详情尚未完整测试。历史搜索测试报告和当前首页方法缺失问题必须分开记录，不能据历史构建成功声称当前工作区编译通过。
