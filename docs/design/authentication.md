# 公共认证能力

完整签名：`public static Integer com.example.sdeam.security.SecurityUtils.getCurrentUserId()`。

```java
import com.example.sdeam.security.SecurityUtils;
Integer userId = SecurityUtils.getCurrentUserId();
```

从服务端 SecurityContext 的 CustomUserDetails 返回原有 user.user_id（Integer）。匿名、缺少认证或不支持的身份对象抛出 `org.springframework.security.authentication.AuthenticationCredentialsNotFoundException`。受保护HTTP请求由过滤链返回JSON 401。不能用前端传入的当前用户ID代替；后台线程应由请求线程显式传递ID。

GET /api/review/list 允许匿名；其他 /api/review 路由默认认证，写请求还需CSRF。评论的归属及发表资格由评论Service负责。本任务不修改评论Entity、Mapper、Service、Controller。认证独立提交不依赖好友/通知迁移，评论分支可提前集成；公共文件最终合并由项目集成阶段处理。

表单登录 POST /api/user/login 使用 application/x-www-form-urlencoded，参数 username（用户名或邮箱）、password。CustomUserDetailsService加载用户，框架校验BCrypt并更新Session ID，将SecurityContext保存在HttpSession。新密码使用 {bcrypt} cost12，兼容原有前缀及无前缀标准BCrypt；不接受明文。身份对象仅内部使用，HTTP返回UserDTO，不包含哈希。

GET /api/user/csrf 返回 {token,headerName}，使用服务端Session保存及默认掩码Token。写请求把token原样放到headerName指定的请求头。登录前先获取，登录成功及退出后重新获取。POST /api/user/logout需要CSRF，成功204并清理Session/Cookie。默认30分钟无活动过期，Cookie HttpOnly、SameSite=Lax；本地HTTP Secure=false，HTTPS启用prod profile或SESSION_COOKIE_SECURE=true。

SessionCredentialFilter在加载身份后对比数据库当前密码哈希，改密前的所有会话在下一次请求401并失效，当前改密会话立即销毁；也能发现并发登录所使用的旧凭据。每次认证请求增加一次用户查询，无需Redis。已经开始执行的请求不会被中途撤回。HTTP不序列化CustomUserDetails或User实体。

现有商品四个GET接口及/uploads资源匿名可用；其他业务默认认证。401、403及认证失败为JSON，不跳转默认登录页。CORS仅允许配置列表并允许凭据，无通配符；推荐同源代理，SameSite=Lax配置面向同站点部署。

接口全集、Vue联调及更多调用示例见 [用户模块](user-module.md)；[验收](../acceptance/user-module.md)区分实际运行与未验证范围。

实现参考：[Spring Security表单认证](https://docs.spring.io/spring-security/reference/7.1/servlet/authentication/passwords/form.html)、[CSRF及登录后刷新](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)。
