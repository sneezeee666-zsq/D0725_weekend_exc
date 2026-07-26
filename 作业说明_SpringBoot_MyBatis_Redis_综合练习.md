# Spring Boot + MyBatis + Redis 综合后端练习

## 一、练习目标

本练习旨在通过实现一个 **用户信息管理** RESTful 服务，掌握以下企业级开发核心技能：

- Spring Boot + Spring MVC 构建 RESTful 服务（覆盖全部常用注解）
- MyBatis 数据持久化与 MySQL 数据库操作（含 **一对一** 和 **一对多** 关联查询）
- Redis 五种基本数据类型（String / Hash / List / Set / ZSet）的业务场景实战
- 缓存策略设计与实现（Cache-Aside 模式、缓存预热、防穿透、防击穿）
- 缓存与数据库一致性处理
- 分层架构设计（Entity → Mapper → Service → Controller）
- 使用 IntelliJ IDEA HTTP Client 进行接口测试与调试

---

## 二、技术栈

| 技术 | 说明 | 状态 |
|------|------|------|
| Spring Boot 3.2.5 | 核心框架 | ✅ 已有 |
| Spring MVC | Web 层框架 | ✅ 已有 |
| MyBatis 3.0.3 | ORM 持久化框架 | ❌ 需引入 `mybatis-spring-boot-starter` |
| MySQL | 关系型数据库 | ❌ 需引入 `mysql-connector-j` |
| Redis + Lettuce | 缓存中间件 + 连接池 | ✅ 已有 |
| Jackson | JSON 序列化 | ✅ 已在 `RedisConfig` 中配置 |
| Lombok | 简化 POJO 代码 | ✅ 已有 |
| Apache Commons Pool2 | Lettuce 连接池依赖 | ✅ 已有 |

---

## 三、现有项目结构

```
d0725_redis_569/
├── pom.xml
├── src/
│   ├── main/
│   │   ├── java/com/nuist/redis/
│   │   │   ├── config/
│   │   │   │   └── RedisConfig.java          ← RedisTemplate 序列化配置
│   │   │   ├── controller/
│   │   │   │   └── RedisDemoController.java   ← 参考示例（含 String/Hash/List/Set/ZSet）
│   │   │   ├── util/
│   │   │   │   └── RedisUtil.java             ← Redis 工具类（可直接复用）
│   │   │   └── D0725Redis569Application.java
│   │   └── resources/
│   │       └── application.yml                ← Redis 连接 + key-prefix 已配置
│   └── test/
│       └── java/com/nuist/redis/
│           └── D0725Redis569ApplicationTests.java
```

> **关键配置：** `app.redis.key-prefix` 值为 `demo:`，所有缓存 Key 需以此前缀开头。

---

## 四、功能需求

### 4.1 用户 CRUD 接口（必做）

| 方法 | URL | 功能 | 请求体/参数 |
|------|-----|------|-------------|
| `GET` | `/api/users/{id}` | 查询单个用户 | — |
| `GET` | `/api/users` | 分页查询用户列表 | `page`, `size`（Query 参数） |
| `POST` | `/api/users` | 新增用户 | JSON（需 `@Valid` 校验） |
| `PUT` | `/api/users/{id}` | 更新用户 | JSON |
| `DELETE` | `/api/users/{id}` | 删除用户 | — |

### 4.2 MyBatis 关联查询接口（必做）

> 关联查询是本练习的重要考察点，要求使用 MyBatis `<association>` 和 `<collection>` 标签实现。

#### 4.2.1 一对一关联：用户 → 用户详情

| 方法 | URL | 功能 | 关联方式 |
|------|-----|------|----------|
| `GET` | `/api/users/{id}/profile` | 查询用户及其详情 | `<association>` |

#### 4.2.2 一对多关联：用户 → 订单列表

| 方法 | URL | 功能 | 关联方式 |
|------|-----|------|----------|
| `GET` | `/api/users/{id}/orders` | 查询用户及其所有订单 | `<collection>` |

### 4.3 Redis 数据类型练习接口（必做）

> 参考 `RedisDemoController.java` 中的示例，为每种 Redis 数据类型设计一个独立业务场景。

| 数据类型 | 业务场景 | API 端点 | 考察点 |
|----------|---------|---------|--------|
| **String** | 缓存用户基本信息 | 融入 CRUD 查询 | Cache-Aside 模式（见第六章） |
| **Hash** | 用户对象 Hash 存储，支持部分字段更新 | `POST /api/redis/hash/user`（写入） `GET /api/redis/hash/user/{id}`（全量读取） `GET /api/redis/hash/user/{id}/{field}`（单字段读取） | `hSet` / `hGet` / `hGetAll` |
| **List** | 用户最近动态时间线（最新在前） | `POST /api/redis/timeline?userId=1&msg=xxx` `GET /api/redis/timeline?userId=1&count=10` | `lPush` / `lRange` |
| **Set** | 文章点赞去重 + 共同好友查询（交集） | `POST /api/redis/like?articleId=1&userId=1` `GET /api/redis/common-friends?user1=1&user2=2` | `sAdd` / `sMembers` / `sIsMember` / `sIntersect` |
| **ZSet** | 用户积分排行榜 | `POST /api/redis/rank/update?userId=1&score=100` `GET /api/redis/rank/top?n=10` `GET /api/redis/rank/{userId}` | `zAdd` / `zReverseRange` / `zRank` |

### 4.4 建表 SQL

```sql
CREATE DATABASE IF NOT EXISTS demo_db DEFAULT CHARACTER SET utf8mb4;
USE demo_db;

-- ==================== 用户表 ====================
CREATE TABLE IF NOT EXISTS users (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL,
    age         INT,
    email       VARCHAR(100),
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ==================== 用户详情表（一对一） ====================
CREATE TABLE IF NOT EXISTS user_profiles (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL UNIQUE,
    phone       VARCHAR(20),
    address     VARCHAR(200),
    avatar      VARCHAR(255),
    bio         VARCHAR(500),
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ==================== 订单表（一对多） ====================
CREATE TABLE IF NOT EXISTS orders (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    order_no    VARCHAR(32)  NOT NULL UNIQUE,
    product     VARCHAR(100) NOT NULL,
    amount      DECIMAL(10,2) NOT NULL,
    status      TINYINT      DEFAULT 0 COMMENT '0待支付 1已支付 2已取消',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ==================== 测试数据 ====================
INSERT INTO users (name, age, email) VALUES
('张三', 25, 'zhangsan@example.com'),
('李四', 30, 'lisi@example.com'),
('王五', 28, 'wangwu@example.com');

INSERT INTO user_profiles (user_id, phone, address, avatar, bio) VALUES
(1, '13800000001', '南京市浦口区', '/avatars/1.png', 'Java 开发工程师'),
(2, '13800000002', '南京市鼓楼区', '/avatars/2.png', '前端开发工程师'),
(3, '13800000003', '南京市江宁区', '/avatars/3.png', '全栈开发工程师');

INSERT INTO orders (user_id, order_no, product, amount, status) VALUES
(1, 'ORD20250701001', 'MacBook Pro', 14999.00, 1),
(1, 'ORD20250701002', '机械键盘', 599.00, 0),
(1, 'ORD20250701003', '显示器', 2299.00, 1),
(2, 'ORD20250702001', 'iPad Air', 4999.00, 1),
(2, 'ORD20250702002', 'AirPods Pro', 1899.00, 0);
```

### 4.5 Spring MVC 注解全覆盖清单（必做）

本次练习要求覆盖以下全部 Spring MVC 常用注解，请确保每个注解在项目中都有明确使用位置：

| 序号 | 注解 | 使用场景 | 建议放置位置 |
|------|------|---------|-------------|
| 1 | `@PathVariable` | URL 路径变量 | `GET /api/users/{id}` 获取 id |
| 2 | `@RequestParam` | Query 参数 | `GET /api/users?page=1&size=10` 获取分页参数 |
| 3 | `@RequestBody` | JSON 请求体 | `POST /api/users` 接收用户 JSON |
| 4 | `@RequestHeader` | 读取请求头 | 新增端点 `GET /api/users/ua`，从 Header `User-Agent` 读取客户端信息 |
| 5 | `@CookieValue` | 读取 Cookie | 新增端点 `GET /api/users/session-info`，从 Cookie `JSESSIONID` 中读取当前会话 ID |
| 6 | `@ModelAttribute` | Query 参数绑定到对象 | 新增端点 `GET /api/users/search`，将 `name` 和 `email` 绑定到 User 查询对象 |
| 7 | `@Valid` / `@Validated` | 参数校验 | `POST /api/users` 和 `PUT /api/users/{id}` 对请求体进行 JSR-303 校验 |
| 8 | `@ExceptionHandler` | 全局异常处理（加分项） | 在 `@RestControllerAdvice` 中统一处理 `MethodArgumentNotValidException`、`BindException` 等 |

#### 4.5.1 注解相关的新增端点

| 方法 | URL | 功能 | 关键注解 |
|------|-----|------|----------|
| `GET` | `/api/users/ua` | 读取请求头中的 User-Agent | `@RequestHeader("User-Agent")` |
| `GET` | `/api/users/session-info` | 读取 Cookie 中的 JSESSIONID | `@CookieValue("JSESSIONID")` |
| `GET` | `/api/users/search` | 按条件搜索用户 | `@ModelAttribute` 绑定查询条件对象 |
| `POST` | `/api/login` | 用户登录，创建 HttpSession | `HttpSession` 对象注入 |

#### 4.5.2 @Valid 校验示例

`User` 实体类中应添加校验注解：

```java
@Data
public class User {
    private Long id;

    @NotBlank(message = "用户名不能为空")
    @Size(min = 2, max = 50, message = "用户名长度2-50个字符")
    private String name;

    @Min(value = 0, message = "年龄不能为负数")
    @Max(value = 150, message = "年龄超出范围")
    private Integer age;

    @Email(message = "邮箱格式不正确")
    private String email;

    // ... 其他字段省略
}
```

#### 4.5.3 @ExceptionHandler 全局异常处理（加分项）

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<?> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        return Result.fail(400, msg);
    }

    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception ex) {
        return Result.fail(500, "服务器内部错误");
    }
}
```

### 4.6 基于 HttpSession 的用户认证流程（必做）

> 学生尚未学习 Token / JWT / OAuth2 等认证机制，本次练习采用最简单、最传统的 **服务器端 HttpSession** 方案实现登录校验。

#### 4.6.1 登录流程

```
┌──────────────────────────────────────────────────┐
│                  Session 认证流程                   │
│                                                    │
│   ① POST /api/login                                │
│      { "username":"张三", "password":"123456" }     │
│              │                                     │
│              ▼                                     │
│      ┌──────────────┐                              │
│      │ 校验用户名密码 │  ← 简化：仅比对 users 表中   │
│      │ 是否匹配       │     name 字段即可             │
│      └──────┬───────┘                              │
│             ▼                                      │
│      ┌──────────────┐                              │
│      │ 创建 HttpSession│  ← session.setAttribute(   │
│      │ 存入 userId     │     "userId", user.getId()) │
│      └──────┬───────┘                              │
│             ▼                                      │
│      ┌──────────────┐                              │
│      │ 响应 Set-Cookie│  ← JSESSIONID=xxxxx         │
│      │ 浏览器自动保存  │                              │
│      └──────────────┘                              │
│                                                    │
│   ② 后续请求自动携带 Cookie: JSESSIONID=xxxxx        │
│      ┌──────────────┐                              │
│      │ LoginInterceptor│ ← 从 session 中取 userId   │
│      │ 校验是否已登录  │                              │
│      └──────────────┘                              │
└──────────────────────────────────────────────────┘
```

#### 4.6.2 接口设计

| 方法 | URL | 功能 | 说明 |
|------|-----|------|------|
| `POST` | `/api/login` | 用户登录 | 接收 `{ "username":"...", "password":"..." }`，校验成功后创建 Session，返回当前用户信息 |
| `GET` | `/api/logout` | 退出登录 | 销毁当前 Session（选做） |
| `GET` | `/api/users/me` | 获取当前登录用户 | 从 `HttpSession` 中读取 `userId`，查询数据库返回 |

#### 4.6.3 需要校验登录的接口

以下接口需要在 **请求已通过 Session 认证** 的前提下才能访问（即 `HttpSession` 中存在 `userId` 属性）：

| 接口 | 校验方式 |
|------|---------|
| `GET /api/users/me` | 从 HttpSession 读取 userId |
| `POST /api/users` | `LoginInterceptor` 拦截校验 |
| `PUT /api/users/{id}` | `LoginInterceptor` 拦截校验 |
| `DELETE /api/users/{id}` | `LoginInterceptor` 拦截校验 |

> 查询类接口（`GET /api/users`、`GET /api/users/{id}`）不做强制登录校验，以降低练习复杂度。

#### 4.6.4 LoginInterceptor 实现参考

```java
@Component
public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"请先登录\"}");
            return false;
        }
        return true;
    }
}
```

```java
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private LoginInterceptor loginInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/api/users/**")
                .excludePathPatterns("/api/users", "/api/users/*");  // GET 请求放行
    }
}
```

#### 4.6.5 LoginController 实现参考

```java
@RestController
public class AuthController {

    @Autowired
    private UserMapper userMapper;

    @PostMapping("/api/login")
    public Result<?> login(@RequestBody LoginRequest req, HttpSession session) {
        // 简化校验：用 name 当用户名，password 可固定为 "123456"
        User user = userMapper.selectByName(req.getUsername());
        if (user == null || !"123456".equals(req.getPassword())) {
            return Result.fail(401, "用户名或密码错误");
        }
        session.setAttribute("userId", user.getId());
        return Result.ok(user);
    }

    @GetMapping("/api/users/me")
    public Result<?> currentUser(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return Result.fail(401, "请先登录");
        }
        User user = userMapper.selectById(userId);
        return Result.ok(user);
    }

    // DTO
   
    record LoginRequest (String username, String password ){}
}
```

> **简化说明：** 密码固定为 `"123456"`，不涉及加密存储。实际企业项目中密码应使用 BCrypt 加密存储，学生可在学完安全章节后自行扩展。

---

## 五、项目结构要求

请在 `com.nuist.redis` 包下新增以下分层：

```
com/nuist/redis/
├── config/
│   ├── RedisConfig.java              (已有，不动)
│   └── WebMvcConfig.java             (新增：注册登录拦截器)
├── interceptor/
│   └── LoginInterceptor.java         (新增：Session 登录校验)
├── controller/
│   ├── AuthController.java            (新增：登录/登出/获取当前用户)
│   ├── RedisDemoController.java       (已有，不动)
│   ├── RedisDataTypeController.java   (新增：Hash/List/Set/ZSet 四个场景)
│   └── UserController.java            (新增：用户 CRUD + 关联查询 + 注解练习端点)
├── entity/
│   ├── User.java                      (新增)
│   ├── UserProfile.java               (新增：一对一)
│   ├── Order.java                     (新增：一对多)
│   └── Result.java                    (新增：统一响应体)
├── mapper/
│   ├── UserMapper.java                (新增)
│   ├── UserProfileMapper.java         (新增)
│   └── OrderMapper.java               (新增)
├── service/
│   ├── UserService.java               (新增：接口)
│   └── impl/
│       └── UserServiceImpl.java       (新增：实现，含缓存逻辑)
├── exception/
│   └── GlobalExceptionHandler.java    (新增：选做加分)
├── runner/
│   └── CacheWarmer.java               (新增：选做加分)
├── util/
│   └── RedisUtil.java                 (已有，直接复用)
└── D0725Redis569Application.java     (已有)
```

MyBatis 映射文件放在 `src/main/resources/mapper/` 下：

```
resources/
├── application.yml
├── db/
│   └── init.sql                       (新增：建表 + 测试数据)
└── mapper/
    ├── UserMapper.xml                  (新增)
    ├── UserProfileMapper.xml           (新增)
    └── OrderMapper.xml                 (新增)
```

### 5.1 需要新增的依赖（pom.xml）

```xml
<!-- MyBatis Spring Boot Starter -->
<dependency>
    <groupId>org.mybatis.spring.boot</groupId>
    <artifactId>mybatis-spring-boot-starter</artifactId>
    <version>3.0.3</version>
</dependency>
<!-- MySQL 驱动 -->
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <scope>runtime</scope>
</dependency>

```

### 5.2 需要新增的 YAML 配置（application.yml）

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/demo_db?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai
    username: root
    password: your_password
    driver-class-name: com.mysql.cj.jdbc.Driver

mybatis:
  mapper-locations: classpath:mapper/*.xml
  type-aliases-package: com.nuist.redis.entity
  configuration:
    map-underscore-to-camel-case: true
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
```

### 5.3 MyBatis 映射文件要求

#### UserMapper.xml

自己写 答案被我删掉了

---

## 六、缓存策略（核心要求）

### 6.1 基础缓存策略（必做）

采用 **Cache-Aside（旁路缓存）** 模式：

```
┌──────────────────────────────────────────────────┐
│                   查询流程                         │
│                                                    │
│  Client ──► GET /api/users/{id}                    │
│                │                                   │
│                ▼                                   │
│         ┌─────────────┐                            │
│         │ 查 Redis     │   Key: demo:user:{id}      │
│         └──────┬──────┘                            │
│         命中 ╱ ╲ 未命中                              │
│          ╱       ╲                                 │
│    返回数据    ┌──────────┐                         │
│               │ 查 MySQL  │                         │
│               └────┬─────┘                         │
│                    ▼                               │
│               ┌──────────┐                         │
│               │ 写入 Redis│   设置过期时间 30 分钟    │
│               │ 返回数据   │                         │
│               └──────────┘                         │
└──────────────────────────────────────────────────┘
```

**要求：**

| 操作 | 缓存行为 |
|------|---------|
| 查询单用户 | 先查 Redis，命中返回；未命中查 MySQL → 写 Redis（TTL 30 分钟） |
| 分页查询 | 以 `demo:user:page:{page}:{size}` 为 Key 缓存分页结果（TTL 5 分钟） |
| 新增用户 | 插入 MySQL → 删除所有分页缓存（模糊匹配 `demo:user:page:*`） |
| 更新用户 | 更新 MySQL → 删除 `demo:user:{id}` + 所有分页缓存 |
| 删除用户 | 删除 MySQL → 删除 `demo:user:{id}` + 所有分页缓存 |

### 6.2 缓存 Key 设计规范

| 用途 | Key 格式 | 示例 |
|------|---------|------|
| 单用户缓存 | `demo:user:{id}` | `demo:user:1` |
| 用户详情缓存 | `demo:user:profile:{id}` | `demo:user:profile:1` |
| 用户订单列表缓存 | `demo:user:orders:{id}` | `demo:user:orders:1` |
| 分页列表缓存 | `demo:user:page:{page}:{size}` | `demo:user:page:1:10` |

> 复用 `@Value("${app.redis.key-prefix}")` 注入前缀，不要在代码中硬编码。

### 6.3 高级缓存特性（选做，完成可获加分）

以下高级特性可选做：

#### 6.3.1 缓存预热

应用启动时，自动将热点数据预加载到 Redis，减少首次查询的"冷启动"延迟。

**实现思路：** 实现 `ApplicationRunner` 接口，在 `run()` 方法中查询所有用户并写入缓存。

```java
@Component
public class CacheWarmer implements ApplicationRunner {
    @Override
    public void run(ApplicationArguments args) {
        // 1. 查询所有用户
        // 2. 遍历写入 Redis（demo:user:{id}）
    }
}
```

#### 6.3.2 防缓存穿透（空值缓存）

当查询一个 **不存在的 ID** 时（如 ID = 99999），MySQL 返回空，大量不存在 ID 的请求会直接穿透到数据库。

**解决方案：** 将 null 值也缓存到 Redis，设置较短过期时间（1~5 分钟）。

```
查询 demo:user:99999 → 缓存未命中 → 查 MySQL → 无数据
    → 缓存空值标记 demo:user:99999 = "NULL_MARKER"（TTL 2 分钟）
    → 下次查询直接返回 404，不再查 MySQL
```

#### 6.3.3 防缓存击穿（本地互斥锁）

当某个 **热门 Key 过期瞬间**，大量并发请求同时查询同一个 Key，全部穿透到数据库，造成瞬时压力。

**解决方案：** 使用 Java `synchronized` 或 `ReentrantLock` 本地互斥锁，只让一个请求去查数据库并重建缓存，其他请求等待。

```java
private final ConcurrentHashMap<Long, ReentrantLock> lockMap = new ConcurrentHashMap<>();

public User getUserById(Long id) {
    // 1. 查 Redis → 命中直接返回
    // 2. 未命中 → 获取该 id 的本地锁
    //    抢到锁 → 双重检查 Redis → 查 MySQL → 写 Redis → 释放锁
    //    未抢到 → 短暂等待后递归调用（或再次查 Redis）
}
```

> **提示：** 学生尚未学习分布式锁，此处只需使用 Java 本地锁即可，重点是理解"防止大量请求同时落到数据库"的核心思想。

---

## 七、测试要求

### 7.1 测试目标

1. **缓存命中验证：** 同一个用户查询两次，第二次不访问数据库
2. **缓存失效验证：** 更新用户后，缓存被删除，下次查询走数据库
3. **关联查询验证：** 查询用户详情时，`UserProfile` 数据正确关联返回

### 7.2 测试方式

**推荐方案：** 使用 H2 内存数据库（模拟 MySQL） + 真实 Redis

- 在 `src/test/resources/application.yml` 中配置 H2 数据源
- 使用 `@Sql` 注解初始化测试数据
- 需连接本地 Redis（确保测试时 Redis 服务运行中）

### 7.3 测试用例参考

```java
@SpringBootTest
@Sql(scripts = "/db/init-test.sql")
class UserServiceTest {

    @Autowired
    private UserService userService;

    @Autowired
    private RedisUtil redisUtil;

    @Value("${app.redis.key-prefix}")
    private String prefix;

    @Test
    void testCacheHit() {
        // 第一次查询 → 走 MySQL → 写入 Redis
        User user1 = userService.getUserById(1L);
        assertNotNull(user1);

        // 清除当前线程的 MyBatis 日志，或使用日志拦截器
        // 第二次查询 → 命中 Redis → 不查 MySQL
        User user2 = userService.getUserById(1L);

        assertEquals(user1.getName(), user2.getName());
        // 验证 Redis 中确实有缓存
        assertTrue(redisUtil.hasKey(prefix + "user:1"));
    }

    @Test
    void testCacheDeleteAfterUpdate() {
        // 先查询一次，建立缓存
        userService.getUserById(1L);
        assertTrue(redisUtil.hasKey(prefix + "user:1"));

        // 更新用户
        User update = new User();
        update.setName("张三改名");
        userService.updateUser(1L, update);

        // 缓存已被删除
        assertFalse(redisUtil.hasKey(prefix + "user:1"));
    }

    @Test
    void testGetUserWithProfile() {
        User user = userService.getUserWithProfile(1L);
        assertNotNull(user.getProfile());
        assertEquals("13800000001", user.getProfile().getPhone());
    }
}
```

### 7.4 H2 测试数据源配置

`src/test/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:h2:mem:testdb;MODE=MySQL;DB_CLOSE_DELAY=-1
    username: sa
    password:
    driver-class-name: org.h2.Driver
  sql:
    init:
      mode: always
      schema-locations: classpath:db/schema-h2.sql
      data-locations: classpath:db/data-h2.sql
```

> 由于 H2 语法与 MySQL 不完全兼容，建议将建表 SQL 适配为 H2 兼容语法放入 `src/test/resources/db/` 目录。

---

## 八、评分标准

| 维度 | 分值 | 说明 |
|------|------|------|
| CRUD 功能完整性 | 15% | 5 个基础 API 端点全部正确实现 |
| 关联查询 | 15% | `<association>` 一对一、`<collection>` 一对多正确实现 |
| Redis 数据类型 | 15% | Hash / List / Set / ZSet 四种类型至少各实现一个业务场景 |
| 基础缓存策略 | 15% | Cache-Aside 模式正确，增删改同步清理缓存 |
| Spring MVC 注解 | 15% | 8 种常用注解全覆盖 |
| 分层架构 & 代码质量 | 10% | 分层清晰、命名规范、异常处理 |
| 测试验证 | 15% | 单元/集成测试验证缓存生效 |
| 高级特性（加分） | +20% | 缓存预热 / 防穿透 / 防击穿 / 全局异常处理（至少实现一项） |

---

## 九、环境要求

| 组件 | 版本要求 | 说明 |
|------|---------|------|
| JDK | 17+ | 项目使用 Java 17 |
| Maven | 3.6+ | 构建工具 |
| MySQL | 5.7+ / 8.0+ | 关系型数据库 |
| Redis | 5.0+ / 6.0+ / 7.0+ | 缓存中间件 |

### 启动步骤

1. 启动 MySQL，执行 `src/main/resources/db/init.sql` 建表和初始化数据
2. 启动 Redis（默认 localhost:6379）
3. 在 `application.yml` 中配置正确的数据库用户名和密码
4. 运行 `mvn spring-boot:run` 启动项目（端口 80）
5. 使用 Postman / curl 测试 API

---

## 十、API 调用示例

### 10.1 用户 CRUD

```bash
# 查询单个用户（@PathVariable）
curl http://localhost:80/api/users/1

# 分页查询（@RequestParam）
curl "http://localhost:80/api/users?page=1&size=5"

# 新增用户（@RequestBody + @Valid）
curl -X POST http://localhost:80/api/users \
  -H "Content-Type: application/json" \
  -d '{"name":"赵六","age":22,"email":"zhaoliu@example.com"}'

# 更新用户（@PathVariable + @RequestBody）
curl -X PUT http://localhost:80/api/users/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"张三改名","age":26,"email":"zhangsan_new@example.com"}'

# 删除用户（@PathVariable）
curl -X DELETE http://localhost:80/api/users/1
```

### 10.2 关联查询

```bash
# 一对一：查询用户及其详情（association）
curl http://localhost:80/api/users/1/profile

# 一对多：查询用户及其订单列表（collection）
curl http://localhost:80/api/users/1/orders
```

响应示例（一对一）：

```json
{
    "code": 200,
    "message": "success",
    "data": {
        "id": 1,
        "name": "张三",
        "age": 25,
        "email": "zhangsan@example.com",
        "profile": {
            "id": 1,
            "phone": "13800000001",
            "address": "南京市浦口区",
            "avatar": "/avatars/1.png",
            "bio": "Java 开发工程师"
        }
    }
}
```

### 10.3 用户登录与 Session 认证

```bash
# ① 登录（创建 HttpSession，响应头会返回 Set-Cookie: JSESSIONID=xxxxx）
curl -v -X POST http://localhost:80/api/login \
  -H "Content-Type: application/json" \
  -d '{"username":"张三","password":"123456"}'

# ② 使用上一步获取的 JSESSIONID 访问需要登录的接口
curl http://localhost:80/api/users/me \
  -b "JSESSIONID=xxxxxxxxxxx"

# ③ 携带 JSESSIONID 新增用户
curl -X POST http://localhost:80/api/users \
  -H "Content-Type: application/json" \
  -b "JSESSIONID=xxxxxxxxxxx" \
  -d '{"name":"赵六","age":22,"email":"zhaoliu@example.com"}'

# ④ 携带 JSESSIONID 更新用户
curl -X PUT http://localhost:80/api/users/1 \
  -H "Content-Type: application/json" \
  -b "JSESSIONID=xxxxxxxxxxx" \
  -d '{"name":"张三改名","age":26,"email":"zhangsan_new@example.com"}'

# ⑤ 携带 JSESSIONID 删除用户
curl -X DELETE http://localhost:80/api/users/1 \
  -b "JSESSIONID=xxxxxxxxxxx"

# ⑥ 退出登录（销毁 Session）
curl http://localhost:80/api/logout \
  -b "JSESSIONID=xxxxxxxxxxx"
```

### 10.4 Spring MVC 注解练习

```bash
# @RequestHeader：读取请求头 User-Agent
curl http://localhost:80/api/users/ua \
  -H "User-Agent: Mozilla/5.0"

# @CookieValue：读取 Cookie 中的 JSESSIONID
curl http://localhost:80/api/users/session-info \
  -b "JSESSIONID=abc123def456"

# @ModelAttribute：将 Query 参数绑定到查询对象
curl "http://localhost:80/api/users/search?name=张三&email=zhangsan@example.com"
```

### 10.5 Redis 数据类型操作

```bash
# =================== Hash ===================
# 以 Hash 结构存储用户（支持部分字段更新）
curl -X POST http://localhost:80/api/redis/hash/user \
  -H "Content-Type: application/json" \
  -d '{"id":1,"name":"张三","age":25,"email":"zhangsan@example.com"}'

# 读取 Hash 中全部字段
curl http://localhost:80/api/redis/hash/user/1

# 读取 Hash 中单个字段
curl http://localhost:80/api/redis/hash/user/1/name

# =================== List ===================
# 添加用户动态（最新在前）
curl -X POST "http://localhost:80/api/redis/timeline?userId=1&msg=今天学习了Spring%20Boot"

# 获取最近 10 条动态
curl "http://localhost:80/api/redis/timeline?userId=1&count=10"

# =================== Set ===================
# 点赞文章（自动去重）
curl -X POST "http://localhost:80/api/redis/like?articleId=1&userId=1"

# 查询共同好友（交集运算）
curl "http://localhost:80/api/redis/common-friends?user1=1&user2=2"

# =================== ZSet ===================
# 更新用户积分
curl -X POST "http://localhost:80/api/redis/rank/update?userId=1&score=950"

# 获取排行榜 Top 10
curl "http://localhost:80/api/redis/rank/top?n=10"

# 查询某用户排名
curl http://localhost:80/api/redis/rank/1
```

### 10.6 使用 IntelliJ IDEA HTTP Client 测试（重要提示）

> 使用 IntelliJ IDEA 内置的 HTTP Client 测试需要 Session 保持的接口时，必须**先调用登录接口获取 JSESSIONID**，并在后续请求中携带。

#### 10.6.1 操作步骤

点小地球

#### 10.6.2 HTTP Client 示例脚本

```http
### ① 用户登录（获取 JSESSIONID，后续请求自动携带）
POST http://localhost:80/api/login
Content-Type: application/json

{
  "username": "张三",
  "password": "123456"
}

### ② 获取当前登录用户（依赖上一步的 JSESSIONID）
GET http://localhost:80/api/users/me

### ③ 新增用户（需要登录态）
POST http://localhost:80/api/users
Content-Type: application/json

{
  "name": "赵六",
  "age": 22,
  "email": "zhaoliu@example.com"
}

### ④ 更新用户（需要登录态）
PUT http://localhost:80/api/users/1
Content-Type: application/json

{
  "name": "张三改名",
  "age": 26,
  "email": "zhangsan_new@example.com"
}

### ⑤ 删除用户（需要登录态）
DELETE http://localhost:80/api/users/1

### ⑥ 查询单个用户（无需登录）
GET http://localhost:80/api/users/2

### ⑦ 退出登录
GET http://localhost:80/api/logout
```

> **关键说明：** IntelliJ IDEA HTTP Client 会自动管理 Cookie——执行登录请求后，响应中的 `Set-Cookie: JSESSIONID=xxxxx` 会被自动保存，同文件中后续请求会自动携带该 Cookie。**无需手动从响应头复制 JSESSIONID**。

#### 10.6.3 curl 手动携带 Cookie 方式

如果使用 curl 测试，则需要**手动提取 JSESSIONID 并携带**：

```bash
# 方式一：使用 -c 保存 Cookie 到文件，后续用 -b 读取
curl -c cookie.txt -X POST http://localhost:80/api/login \
  -H "Content-Type: application/json" \
  -d '{"username":"张三","password":"123456"}'

curl -b cookie.txt http://localhost:80/api/users/me

# 方式二：使用 -v 查看响应头，手动复制 JSESSIONID 值
curl -v -X POST http://localhost:80/api/login \
  -H "Content-Type: application/json" \
  -d '{"username":"张三","password":"123456"}'
# 从输出中找到 Set-Cookie: JSESSIONID=ABC123...
# 然后在后续请求中手动携带：
curl -b "JSESSIONID=ABC123..." http://localhost:80/api/users/me
```

---

## 十一、Redis 各数据类型 Key 设计参考

| 数据类型 | 业务场景 | Key 格式 | 操作方法 |
|----------|---------|---------|----------|
| String | 用户缓存 | `demo:user:{id}` | `set(key, user, 1800)` / `get(key)` |
| Hash | 用户 Hash 存储 | `demo:hash:user:{id}` | `hSet(key, field, value)` / `hGet(key, field)` / `hGetAll(key)` |
| List | 用户动态时间线 | `demo:timeline:{userId}` | `lPush(key, msg)` / `lRange(key, 0, count-1)` |
| Set | 文章点赞用户 | `demo:likes:article:{articleId}` | `sAdd(key, userId)` / `sMembers(key)` |
| Set | 用户好友 | `demo:friends:{userId}` | `sAdd(key, friendId)` / `sIntersect(key1, key2)` |
| ZSet | 积分排行榜 | `demo:rank:score` | `zAdd(key, userId, score)` / `zReverseRange(key, 0, n-1)` / `zRank(key, userId)` |

---

## 十二、提交要求

1. **完整的可运行项目代码**（包含 pom.xml、源码、配置文件、MyBatis XML 映射文件）
2. **SQL 初始化脚本**（`src/main/resources/db/init.sql`，包含建表和数据）
3. **H2 测试脚本**（`src/test/resources/db/schema-h2.sql` 和 `data-h2.sql`）
4. **单元测试/集成测试代码**（至少包含缓存命中验证和关联查询验证）
5. **简要说明文档（README.md）**，包含：
   - 技术栈清单
   - 环境准备与启动步骤
   - API 接口一览表（标注每个端点使用的注解）
   - 缓存策略说明（含 Key 设计表）
   - 高级特性实现思路（若有）

---

> **提示：** 已有的 `RedisUtil` 工具类和 `RedisDemoController` 中有大量可直接参考的代码模式（如 Key 拼接、过期时间设置、Hash 操作、List 操作、Set 交集、ZSet 排行等），建议先仔细阅读后再动手实现。
