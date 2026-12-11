# 工程与架构现状

本文件仅描述仓库可核对的工程事实，不补造技术选型理由，也不表示依赖已经下载或应用已经运行成功。

## 权威来源

| 来源 | 当前可核对内容 |
| ---- | ---- |
| [pom.xml](../../pom.xml) | Java 17、Spring Boot 父版本 4.2.0；声明 Web MVC、JDBC、MySQL 驱动、DevTools 及 JDBC/Web MVC 测试依赖 |
| [Maven Wrapper 配置](../../.mvn/wrapper/maven-wrapper.properties) | Maven 分发版本 3.10.1；使用根目录 mvnw / mvnw.cmd |
| [启动类](../../src/main/java/com/example/sdeam/SDeamApplication.java) | `com.example.sdeam` 包下的 Spring Boot 入口 |
| [应用配置](../../src/main/resources/application.yaml) | 应用名、MySQL数据源与MyBatis映射配置，以文件为准，不在文档复制口令 |
| [测试类](../../src/test/java/com/example/sdeam/SDeamApplicationTests.java) | 仅有 `@SpringBootTest` 的 `contextLoads` 测试；本次未执行 |
| [entity 包](../../src/main/java/com/example/sdeam/entity/) | 24 个独立 POJO；字段及类型以源码为准，规则见 [实体设计](entities.md) |

版本和依赖以后以配置文件为准，修改时同步调整此索引说明，避免将此表视为另一份依赖清单。

## 当前结构与设计边界

- `src/main/java/` 包含启动入口、24个实体，以及商品Controller、Service、Mapper和搜索/详情DTO；详情采用公共DTO+专属DTO组合，由Service分次查询并组装，沿用现有分层。
- `src/main/resources/mapper/` 包含MyBatis XML；根目录sql/维护建表及模拟数据，详见设计索引。搜索与详情复用productPrices，搜索列表/计数复用searchConditions。
- `src/test/java/` 已有搜索、标签、数据源与上下文测试，历史结果见日志；详情待完整测试。
- 前端确认Vue 3/Vite/JavaScript/Vue Router/Fetch，frontend/仍为不完整草稿；视觉资料见[前端入口](frontend/README.md)，不视为可运行或联调完成。
- 实体采用普通 Java 代码，具有 private 字段、无参构造和 Getter/Setter；通过 ID 关联，不继承、不嵌套 Entity 或关联集合，不使用 Lombok/JPA 注解。金额和优惠比例使用 BigDecimal，日期和时间使用 LocalDate、LocalDateTime，状态等使用 String。
- 当前实体规则见[实体设计](entities.md)，HTTP接口以[商品浏览契约](product-browsing-api.md)为准；详情改为/api/store/products/{productId}，不使用统一响应包装，语言仅返回ID与名称。
- 当前用户已编写首页Service和Mapper；本轮Maven compile及真实HTTP商品浏览验收通过。静态资源直接置于src/main/resources/static/uploads，沿用Spring Boot默认资源映射，未改配置或业务源码。精确范围与当前数据部署状态统一见[status](../status/status.md)。

## 用户模块后端（2026-12-11）

已增加Spring Security依赖、config/security、User/Friend/Notification Controller与Service，以及Mapper接口+XML/ResultMap。实体增至26个。使用Session/Cookie/BCrypt，不引入JWT、Redis或WebSocket。公共认证独立提交1b7adb3；当前接口、流程和模块调用见[认证](authentication.md)及[用户模块](user-module.md)，实际测试见[验收](../acceptance/user-module.md)。上文历史测试/开发描述不作为最新进度，最新状态以status为准。
