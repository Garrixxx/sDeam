# 工程与架构现状

本文件仅描述仓库可核对的工程事实，不补造技术选型理由，也不表示依赖已经下载或应用已经运行成功。

## 权威来源

| 来源 | 当前可核对内容 |
| ---- | ---- |
| [pom.xml](../../pom.xml) | Java 17、Spring Boot 父版本 4.2.0；声明 Web MVC、JDBC、MySQL 驱动、DevTools 及 JDBC/Web MVC 测试依赖 |
| [Maven Wrapper 配置](../../.mvn/wrapper/maven-wrapper.properties) | Maven 分发版本 3.10.1；使用根目录 mvnw / mvnw.cmd |
| [启动类](../../src/main/java/com/example/sdeam/SDeamApplication.java) | `com.example.sdeam` 包下的 Spring Boot 入口 |
| [应用配置](../../src/main/resources/application.yaml) | 仅设置应用名 sDeam；未配置数据源 |
| [测试类](../../src/test/java/com/example/sdeam/SDeamApplicationTests.java) | 仅有 `@SpringBootTest` 的 `contextLoads` 测试；本次未执行 |
| [entity 包](../../src/main/java/com/example/sdeam/entity/) | 23 个独立 POJO；字段及类型以源码为准，规则见 [实体设计](entities.md) |

版本和依赖以后以配置文件为准，修改时同步调整此索引说明，避免将此表视为另一份依赖清单。

## 当前结构与设计边界

- `src/main/java/` 当前包含启动入口及 `com.example.sdeam.entity` 包下的 23 个实体，尚无业务 Controller、Service 或数据访问实现。
- `src/main/resources/` 当前只有应用配置，尚无建表 SQL、迁移脚本或前端页面。
- `src/test/java/` 有初始上下文测试，尚无业务测试。
- 前端框架已由用户确认采用 Vue；[前端设计初稿](frontend/README.md) 为设计资料及静态制图源，未创建正式前端工程、路由或业务页面，Vue版本及构建工具等仍待确认。
- 实体采用普通 Java 代码，具有 private 字段、无参构造和 Getter/Setter；通过 ID 关联，不继承、不嵌套 Entity 或关联集合，不使用 Lombok/JPA 注解。金额和优惠比例使用 BigDecimal，日期和时间使用 LocalDate、LocalDateTime，状态等使用 String。
- 当前实体规则见 [实体设计](entities.md)，HTTP 接口仍参考 [设计索引中的报告](README.md) 并核对新模型；实际表结构、数据库约束及前端方案仍需后续设计。
- 实体独立编译已通过，完整工程 Maven 构建尚未通过；数据库连接和启动测试未执行。验证详情与当前阻塞统一见 [status](../status/status.md)，不能据此判断 MySQL 已连接或接口可运行。
