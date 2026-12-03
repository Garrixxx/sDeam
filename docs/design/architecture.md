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

版本和依赖以后以配置文件为准，修改时同步调整此索引说明，避免将此表视为另一份依赖清单。

## 当前结构与设计边界

- `src/main/java/` 当前只有启动入口，尚无业务 Controller、Service 或数据访问实现，不预设具体分层包结构。
- `src/main/resources/` 当前只有应用配置，尚无建表 SQL、迁移脚本或前端页面。
- `src/test/java/` 有初始上下文测试，尚无业务测试。
- HTTP 接口及概念实体方案见 [设计索引中的报告](README.md)，与代码实现状态分开理解。数据库实际表名、字段、约束和前端方案仍待设计确认。
- 数据源连接、依赖解析及启动测试尚未在本次文档任务中验证；不能仅凭依赖声明判断 MySQL 已连接或接口可运行。开发进度和后续验证事项以 [status](../status/status.md) 为准。
