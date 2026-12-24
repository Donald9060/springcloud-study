# springcloud-study

## 1. 认识微服务

### 1.1 单体架构

- 将业务的所有功能集中在一个项目中开发，打成一个包部署
- 优点：
  - 架构简单
  - 部署成本低
- 缺点：
  - 耦合度高

### 1.2 分布式架构

- 根据业务功能对系统进行拆分，每个业务模块作为独立的项目开发，称为一个服务
- 优点：
  - 降低服务耦合
  - 有利于服务升级拓展
- 缺点：
  - 部署成本高
  - 随着业务的复杂度增加，分布式架构的部署和管理会增加复杂度

### 1.3 微服务

微服务是一种经过良好架构设计的 **分布式** 架构方案，微服务架构特征：

- 单一职责：微服务拆分粒度更小，每一个服务都对应唯一的业务能力，做到单一职责，避免重复业务开发
- 面向服务：微服务对外暴露业务接口
- 自治：团队独立、技术独立、数据独立、部署独立
- 隔离性强：服务调用做好隔离、容错、降级，避免出现级联问题

### 1.4 微服务技术对比

| 功能组件 | Spring Cloud | Spring Cloud Alibaba |
| :-------- | :------------------------------------------------------------------ | :--------------------- |
| 注册中心 | Eureka | Nacos |
| 服务远程调用 | Feign（HTTP 协议） | Feign |
| 配置中心 | Spring Cloud Config | Nacos Config |
| 服务网关 | Spring Cloud Gateway（Zuul 已停维并移除） | Spring Cloud Gateway |
| 服务监控和保护 | Spring Cloud CircuitBreaker / Resilience4j（Hystrix 已停维并移除） | Sentinel |

### 1.5 Spring Cloud

- Spring Cloud 是目前国内使用最广泛的微服务框架，官网地址：<https://spring.io/projects/spring-cloud>
- Spring Cloud 集成了各种微服务功能组件，并基于 Spring Boot 实现了这些组件的自动装配，从而提供了良好的开箱即用体验

## 2. 服务拆分及远程调用

### 2.1 服务拆分

- 单一职责：不同微服务，不要重复开发相同业务
- 数据独立：不要访问其他微服务的数据库
- 面向服务：将自己的业务暴露为接口，供其他微服务调用

### 2.2 远程调用

- 基于 RestTemplate 发起的 HTTP 请求实现远程调用
- HTTP 请求做远程调用是与语言无关的调用，只要知道对方的 IP，端口，接口路径，请求参数即可

> **注意**：RestTemplate 仅是入门演示方案，本项目中已被 Feign 替代（见第 5 章），项目里不包含 RestTemplate 相关代码

**提供者与消费者**

- 服务提供者：一次业务中，被其他微服务调用的服务（提供接口给其他微服务）
- 服务消费者：一次业务中，调用其他微服务的服务（调用其他微服务提供的接口）

> **注意**：提供者与消费者角色是相对的，一个服务可以同时是服务提供者和服务消费者

## 3. Nacos 注册中心

Nacos（Dynamic Naming and Configuration Service）是阿里巴巴开源的，用于服务发现与配置管理的核心微服务组件，是 Spring Cloud Alibaba 生态的基石，也是国内微服务架构的主流选择

### 3.1 服务注册到 Nacos

- 启动 Nacos 服务

```bash
# 注意: NACOS_AUTH_TOKEN 为官方示例值, 仅限本地学习使用, 生产环境务必自行生成随机密钥
docker run -d \
  --name nacos \
  --restart=unless-stopped \
  -e MODE=standalone \
  -e NACOS_AUTH_TOKEN=SecretKey012345678901234567890123456789012345678901234567890123456789 \
  -e NACOS_AUTH_IDENTITY_KEY=root \
  -e NACOS_AUTH_IDENTITY_VALUE=root \
  -p 8080:8080 \
  -p 8848:8848 \
  -p 9848:9848 \
  -v $HOME/nacos/logs:/home/nacos/logs \
  -v $HOME/nacos/data:/home/nacos/data \
  nacos/nacos-server:v3.2.4
```

- 控制台地址：`http://localhost:8080`（Nacos 3.x 控制台端口），服务端注册/配置端口为 `8848`

- 在父工程中添加 spring-cloud-alibaba 的管理依赖

```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>com.alibaba.cloud</groupId>
      <artifactId>spring-cloud-alibaba-dependencies</artifactId>
      <version>2025.1.0.0</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>
```

- 添加 Nacos 的客户端依赖

```xml
<!-- order-service, user-service -->
<dependency>
  <groupId>com.alibaba.cloud</groupId>
  <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
</dependency>
```

- 添加 Nacos 地址

```yaml
# order-service, user-service
spring:
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848 # Nacos 服务地址
        username: ${NACOS_USERNAME:nacos} # 登录 Nacos 的认证信息
        password: ${NACOS_PASSWORD:root}
```

### 3.2 集群负载均衡策略

- 设置集群为 `SH`

```yaml
# order-service
spring:
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
        cluster-name: SH # 配置集群名称, 例如: SH 代表上海集群, 默认 DEFAULT
```

- 开启 Nacos 负载均衡策略

```yaml
# order-service
spring:
  cloud:
    loadbalancer:
      # 开启 Nacos 权重与集群优先负载均衡
      nacos:
        enabled: true # 优先同集群, 无则跨集群 + 权重随机
```

**NacosLoadBalancer 负载均衡策略**

- 优先选择同集群服务实例列表
- 本地集群找不到提供者，才去其他集群寻找，并且会报警告
- 确定了可用实例列表后，再按实例权重随机选择一个实例

**根据权重负载均衡**

- Nacos 控制台可以设置实例的权重值，`0~10000` 之间（默认 `1`，设为 `0` 则不接收流量）
- 同集群内的多个实例，权重越高被访问的频率越高
- 权重设置为 `0` 则完全不会被访问

### 3.3 环境隔离-namespace

- Nacos 控制台可以创建不同的 namespace，用于隔离不同的环境
  - 每个 namespace 都有唯一的 ID，用于标识不同的环境
  - 服务设置 namespace 后，服务实例会被注册到对应的 namespace 中，服务消费者会根据 namespace 来发现服务实例

**namespace 配置**

- 在服务 `application.yml` 中配置目标环境的命名空间 ID：

```yaml
# order-service (实验性配置, 验证完环境隔离效果后已从项目中移除)
spring:
  cloud:
    nacos:
      discovery:
        namespace: 2ded518b-ea12-43b9-809c-8482d367dc3f # 命名空间 ID, 用于环境隔离, "" 代表默认 public
```

- 访问 `order-service`，因为 namespace 不同，会导致找不到 `user-service`

> **注意**：默认 namespace 为 `public`，可以在 Nacos 控制台中配置不同的 namespace，例如：`dev`，`test`，`prod` 等，`yaml` 文件配置的时候需要使用 `命名空间 ID`

### 3.4 临时实例和非临时实例

Nacos 的临时实例（Ephemeral Instance）和非临时实例（Persistent Instance）是其服务发现机制中的两种核心实例类型，它们在健康检查，生命周期管理，数据存储和适用场景等方面存在本质区别

**健康检查机制**

- 临时实例：Nacos 2.x/3.x 默认基于 gRPC 长连接保活进行健康检测，连接断开后服务端会自动剔除实例（早期 Nacos 1.x 采用客户端 HTTP 心跳模式，默认每 5 秒发送一次心跳，15 秒未收到标记为 `不健康`，30 秒未收到则从服务列表中剔除）
- 非临时实例：采用服务端主动探活模式。Nacos 服务端会定期（基础探测间隔约 2~5 秒，失败后按退避策略调整）向注册的服务实例发起健康检查请求（如 TCP 端口探测，HTTP 接口探测）。即使实例宕机，Nacos 也只会将其状态标记为 `不健康`，而不会将其从服务列表中删除

**生命周期与数据存储**

- 临时实例：其生命周期与服务实例的运行状态紧密绑定。实例信息仅存在于 Nacos 的内存中，不会被持久化。因此，一旦 Nacos 服务端重启，所有临时实例的注册信息都会丢失，需要客户端重新注册
- 非临时实例：其注册信息会被持久化到 Nacos 的磁盘（数据库）中。即使 Nacos 服务端重启，这些实例信息依然存在，保证了服务注册信息的一致性

```yaml
# user-service
spring:
  cloud:
    nacos:
      discovery:
        ephemeral: true # 默认临时实例
```

**区别**

| 特性维度 | 临时实例（Ephemeral） | 非临时实例（Persistent） |
| :------ | :----------------------- | :-------------------------- |
| 健康检查 | 客户端 gRPC 长连接保活（1.x 为心跳上报） | 服务端主动探测 |
| 生命周期 | 连接断开或心跳超时后自动从注册表中剔除 | 实例宕机不会被剔除，需要手动删除 |
| 数据存储 | 仅存储在 Nacos 内存中，不会被持久化 | 持久化到 Nacos 磁盘（数据库），重启不丢失 |
| 一致性模型 | 对应 AP 模式（高可用优先） | 对应 CP 模式（强一致性优先） |
| 典型场景 | 频繁启停的微服务（如 K8s Pod） | 长期稳定的基础服务（如 MySQL，Redis） |

> **注意**：
> - 不可变性：一个服务一旦作为临时实例注册到 Nacos，就无法直接修改为非临时实例，反之亦然。如果需要更改，必须先下线（删除）该服务，然后修改配置再重新注册
> - 误用风险：对于支付、订单等动态业务微服务，强烈建议使用默认的临时实例。如果错误地将其配置为非临时实例（`ephemeral: false`），虽然健康检查失败后会被标记为不健康（正常情况下不会继续路由流量），但实例宕机或弹性缩容下线后不会被自动剔除，会在注册表中长期残留为僵尸实例，直到手动删除，给运维管理与实例监控带来隐患

## 4. Nacos 配置管理

### 4.1 统一配置管理

- 在 Nacos 中添加配置信息
  - 配置管理 → 配置列表 → 创建配置 → 填写配置信息 → 发布
  - 配置信息：配置文件的 ID，配置分组，配置文件内容（如 yaml，properties）
    - Data ID: common.yaml
    - Group: DEFAULT_GROUP
    - 配置格式：yaml
    - 配置内容：

      ```yaml
      pattern:
        dateformat: yyyy-MM-dd HH:mm:ss
      ```
- 引入 Nacos 的配置管理客户端依赖

```xml
<!-- user-service -->
<dependency>
  <groupId>com.alibaba.cloud</groupId>
  <artifactId>spring-cloud-starter-alibaba-nacos-config</artifactId>
</dependency>
```

- 配置 Nacos 配置管理客户端

```yaml
# user-service
spring:
  config:
    # Spring Boot 3.x/4.x 声明远程配置源
    # 每个配置文件 (Data ID) 都用 optional:nacos: 前缀声明
    # 配置文件需要在配置管理设置, 且格式与 file-extension 匹配
    # 如果某个配置不存在, optional: 会防止启动失败
    # 注意: dataId 需与 Nacos 控制台完全一致 (含 .yaml 后缀), optional: 前缀会静默跳过不存在的配置
    import:
      - optional:nacos:user-service.yaml
      - optional:nacos:common.yaml
  cloud:
    nacos:
      # 配置管理: 动态刷新配置
      config:
        server-addr: localhost:8848
        file-extension: yaml # 配置文件格式 (如 yaml, properties)
        group: DEFAULT_GROUP # 配置分组, 默认是 DEFAULT_GROUP
        namespace: "" # 命名空间 ID, 用于环境隔离, "" 代表默认 public
        username: ${NACOS_USERNAME:nacos} # 登录 Nacos 的认证信息
        password: ${NACOS_PASSWORD:root}
        refresh-enabled: true # 支持 Nacos 的动态刷新功能
```

- 将 `pattern.dateformat` 配置注入到 `UserController` 中

```java
@RestController
public class UserController {
  // 注入 nacos 中的配置属性, 默认值兜底
  @Value("${pattern.dateformat:yyyy-MM-dd HH:mm:ss}")
  private String dateFormat;
}
```

### 4.2 配置自动刷新

Nacos 支持自动刷新配置，可以在配置管理中配置刷新策略，从而实现配置的实时生效

- 配置自动刷新

```yaml
# user-service
spring:
  cloud:
    nacos:
      config:
        refresh-enabled: true # 开启配置刷新
```

- @Value 注解：用于注入配置属性值，需配合 @RefreshScope 实现配置刷新后的实时生效

```java
// user-service
@RestController
@RefreshScope
public class UserController {
  // 注入 nacos 中的配置属性, 默认值兜底
  @Value("${pattern.dateformat:yyyy-MM-dd HH:mm:ss}")
  private String dateFormat;
}
```

- @ConfigurationProperties 注解：用于将配置属性绑定到 Java 类中，从而实现配置刷新后的实时生效

```java
// user-service
@Data
@Component
@ConfigurationProperties(prefix = "user")
public class UserProperties {
  private String username;
  private Integer age;
}
```

> **注意**：
> - 不是所有配置都适合放到 Nacos 配置中心，维护起来比较麻烦
> - 建议将一些关键参数，需要运行时调整的参数，放到配置中心，从而实现配置的实时生效

### 4.3 多环境配置共享

在早期 Spring Cloud（配合 `bootstrap.yml`）中，微服务启动时会自动按约定从 Nacos 读取多个配置文件：

- `[spring.application.name]-[spring.profiles.active].yaml`，例如 `user-service-dev.yaml`
- `[spring.application.name].yaml`，例如 `user-service.yaml`

无论 profile 如何变化，`[spring.application.name].yaml` 都会被加载，因此多环境共享配置可以写入这个文件，默认优先级为：`服务名-环境.yaml` > `服务名.yaml` > 本地配置

> **注意**：在 Spring Boot 3.x/4.x 的 `spring.config.import` 方式下（见 4.1 节），不再自动按服务名和环境名隐式加载配置，只有显式声明在 `spring.config.import` 中的 Data ID 才会被加载，且覆盖优先级遵循 `import` 声明顺序（后声明的配置覆盖先声明的配置，远程导入配置覆盖本地配置）

### 4.4 Nacos 集群搭建

Nacos 集群搭建可以提高 Nacos 的高可用性和可扩展性，避免单点故障

**集群架构**

- Nacos 集群由多个 Nacos 节点组成，节点之间同时使用两种一致性协议：AP 模式的临时实例通过 **Distro** 协议同步，CP 模式的非临时实例及配置元数据通过 **Raft** 协议同步
- 客户端可以连接任意一个 Nacos 节点，如果某个节点宕机，客户端会自动切换到其他节点
- Nacos 集群通常配合 Nginx 实现负载均衡和高可用，多节点集群需配置共享的外部 MySQL 数据库用于配置与元数据持久化（不能使用单机内嵌 Derby）

**搭建步骤**

- 准备多台服务器或虚拟机，并准备共享的外部 MySQL 数据库（导入 Nacos 官方建表脚本）
- 在每台服务器上安装 Nacos，在 `application.properties` 中启用外部 MySQL 持久化配置
- 修改 Nacos 配置文件 `cluster.conf`，添加所有节点的 IP 地址
- 启动所有 Nacos 节点
- 配置 Nginx 反向代理（同时代理 HTTP 与 gRPC 端口），实现负载均衡

**cluster.conf 配置示例**

```properties
# 假设有三个 Nacos 节点
192.168.1.10:8848
192.168.1.11:8848
192.168.1.12:8848
```

**Nginx 配置示例**

```nginx
# HTTP 代理 (80 -> 8848)
http {
  upstream nacos-cluster {
    server 192.168.1.10:8848;
    server 192.168.1.11:8848;
    server 192.168.1.12:8848;
  }

  server {
    listen 80;
    server_name nacos.example.com;

    location / {
      proxy_pass http://nacos-cluster;
      proxy_set_header Host $host;
      proxy_set_header X-Real-IP $remote_addr;
    }
  }
}

# gRPC 代理 (serverPort + 1000: 1080 -> 9848, 需启用 Nginx stream 模块)
stream {
  upstream nacos-cluster-grpc {
    server 192.168.1.10:9848;
    server 192.168.1.11:9848;
    server 192.168.1.12:9848;
  }

  server {
    listen 1080;
    proxy_pass nacos-cluster-grpc;
  }
}
```

> **注意**：Nacos 2.x/3.x 客户端默认通过 gRPC 长连接通信，端口规则为主端口 `+ 1000`（客户端配置 `nacos.example.com:80` 时，gRPC 会自动请求 `1080` 端口并转发至各节点的 `9848` 端口），因此 Nginx 必须同时配置 `stream` 模块代理 gRPC 端口

**客户端配置**

```yaml
spring:
  cloud:
    nacos:
      discovery:
        server-addr: nacos.example.com:80 # 使用 Nginx 代理地址
```

## 5. HTTP 客户端 Feign

OpenFeign 是一个独立的声明式 Java HTTP 客户端库，Spring Cloud OpenFeign 将其整合到 Spring Cloud 生态中，用于调用其他微服务的 HTTP 接口。它基于注解，提供了简单的 API，从而简化了 HTTP 客户端的开发

### 5.1 定义和使用 Feign 客户端

- 引入依赖

```xml
<!-- order-service -->
<dependency>
  <groupId>org.springframework.cloud</groupId>
  <artifactId>spring-cloud-starter-openfeign</artifactId>
</dependency>
```

- 在 `order-service` 中的启动类添加注解开启 Feign 的功能

```java
@SpringBootApplication
@EnableFeignClients
public class OrderApplication {
  public static void main(String[] args) {
    SpringApplication.run(OrderApplication.class, args);
  }
}
```

- 定义 Feign 客户端接口

```java
@FeignClient("user-service")
public interface UserClient {
  @GetMapping("/user/{id}")
  User findById(@PathVariable("id") Long id);
}
```

- 在 `order-service` 中使用 Feign 客户端调用 `user-service` 的接口

```java
@Service
public class OrderService {
  private final OrderMapper orderMapper;
  private final UserClient userClient;

  public OrderService(OrderMapper orderMapper, UserClient userClient) {
    this.orderMapper = orderMapper;
    this.userClient = userClient;
  }

  public Order queryOrderById(Long orderId) {
    // 查询订单
    Order order = orderMapper.findById(orderId);

    // 使用 Feign 调用用户服务
    // 查询用户
    User user = userClient.findById(order.getUserId());
    order.setUser(user);

    return order;
  }
}
```

> **注意**：以上是 Feign 的基础用法。本项目最终采用了 5.4 节的方式二，将 `UserClient` 抽取到独立的 `feign-api` 模块，启动类通过 `@EnableFeignClients(clients = UserClient.class, defaultConfiguration = DefaultFeignConfiguration.class)` 显式注册

### 5.2 Feign 日志配置

**配置文件方式**

- 全局生效

```yaml
# order-service
spring:
  cloud:
    openfeign:
      client:
        config:
          default: # 默认配置
            connect-timeout: 5000
            read-timeout: 5000
            logger-level: BASIC
```

- 局部生效

```yaml
# order-service
spring:
  cloud:
    openfeign:
      client:
        config:
          user-service:
            logger-level: BASIC
```

**注解方式**

- 配置 Feign 日志级别

```java
public class DefaultFeignConfiguration {
  @Bean
  public Logger.Level logLevel() {
    // 包含四种不同的级别: NONE, BASIC, HEADERS, FULL
    return Logger.Level.BASIC;
  }
}
```

- 全局生效

```java
@EnableFeignClients(defaultConfiguration = DefaultFeignConfiguration.class)
```

- 局部生效：在 `@FeignClient` 的 `configuration` 属性上指定配置类，只对当前客户端生效

```java
// 注意: 被指定的配置类不要加 @Configuration 注解, 否则会被组件扫描成全局配置
@FeignClient(value = "user-service", configuration = UserFeignConfiguration.class)
public interface UserClient {
  // ...
}
```

> **说明**：全局生效用 `@EnableFeignClients(defaultConfiguration = ...)`，局部生效用 `@FeignClient(configuration = ...)`；`UserFeignConfiguration` 中同样定义 `Logger.Level` 类型的 `Bean`，只是作用范围被限定在该客户端

### 5.3 Feign 添加 HttpClient 支持

- 引入依赖

```xml
<!-- order-service -->
<dependency>
  <groupId>io.github.openfeign</groupId>
  <artifactId>feign-hc5</artifactId>
</dependency>
```

- 配置连接池

```yaml
# order-service
spring:
  cloud:
    openfeign:
      httpclient:
        # 全局连接池 (HC4/HC5 共用)
        max-connections: 200 # 最大连接数
        max-connections-per-route: 50 # 每个路由的最大连接数
        time-to-live: 900
        time-to-live-unit: seconds
        # 启用 HC5; 响应超时以 5.2 节配置的 read-timeout 为准, 不再重复配置 socket-timeout
        hc5:
          enabled: true
          connection-request-timeout: 5
          connection-request-timeout-unit: minutes
```

### 5.4 Feign 的最佳实践

- 方式一（继承）：给消费者的 FeignClient 和提供者的 Controller 定义统一的父接口作为标准

```java
public interface UserAPI {
  @GetMapping("/user/{id}")
  User findById(@PathVariable("id") Long id);
}
```

```java
@FeignClient("user-service")
public interface UserClient extends UserAPI {
}
```

```java
@RestController
public class UserController implements UserAPI {
  @Override
  public User findById(@PathVariable("id") Long id) {
    // 实现业务
    return userService.queryById(id);
  }
}
```

- 方式二（抽取）：将 FeignClient 抽取为独立模块，并且把接口有关的 POJO，默认的 Feign 配置都放到这个模块中，提供给消费者使用

当定义的 FeignClient 不在 SpringApplication 的扫描包范围时，这些 FeignClient 无法使用，可以使用 `@EnableFeignClients` 注解指定扫描包范围

**指定 FeignClient 所在包**

```java
@EnableFeignClients(basePackages = "org.example.feign")
```

**指定 FeignClient 字节码**

```java
@EnableFeignClients(clients = {UserClient.class})
```

## 6. 统一网关 Gateway

### 6.1 为什么需要网关

- 身份认证和权限校验
- 服务路由，负载均衡
- 请求限流

### 6.2 网关的技术实现

在 Spring Cloud 中网关的实现包括 Gateway 和 Zuul（Zuul 官方已停止维护，目前主流采用 Gateway）

- Zuul 是基于 Servlet 的实现，属于阻塞式网关
- Spring Cloud Gateway 是基于 Spring WebFlux 的响应式实现，属于非阻塞式网关，具备更好的性能

### 6.3 网关的配置

- 引入依赖

```xml
<!-- gateway -->
<dependency>
  <groupId>com.alibaba.cloud</groupId>
  <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
</dependency>
<dependency>
  <groupId>org.springframework.cloud</groupId>
  <artifactId>spring-cloud-starter-gateway-server-webflux</artifactId>
</dependency>
<dependency>
  <groupId>org.springframework.cloud</groupId>
  <artifactId>spring-cloud-starter-loadbalancer</artifactId>
</dependency>
```

- 配置网关

```yaml
# gateway
server:
  port: 10010 # 网关端口
spring:
  application:
    name: gateway # 服务名称
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848 # nacos 地址
        username: ${NACOS_USERNAME:nacos}
        password: ${NACOS_PASSWORD:root}
    gateway:
      server:
        webflux:
          # 网关路由配置
          routes:
            # `-` 声明列表 (数组) 中的一个元素
            - id: user-service # 路由的 ID, 唯一即可
              uri: lb://user-service # Nacos 中注册的服务名
              predicates: # 路由断言, 判断请求是否符合路由规则的条件
                - Path=/user/** # 匹配的路径, 以 /user/ 开头
            - id: order-service
              uri: lb://order-service
              predicates:
                - Path=/order/**
```

### 6.4 路由配置

- 路由 id：路由的唯一标识符
- 路由目标（uri）：路由的目标地址，http 代表固定地址，lb 代表根据服务名负载均衡
- 路由断言（predicates）：路由的条件，用于判断请求是否符合路由规则
- 路由过滤器（filters）：对请求或响应进行处理

**路由断言工厂（Route Predicate Factory）**

Spring 提供了多个路由断言工厂，用于根据不同的条件判断请求是否符合路由规则

| 断言工厂名称 | 说明 | 配置示例 |
| :----------- | :------------------------------------------- | :----------------------------------------------------------------- |
| Path | 根据请求的 URI 路径进行匹配，支持通配符和变量 | `- Path=/api/v1/users/**` |
| Method | 根据 HTTP 请求方法（GET，POST，PUT，DELETE 等）进行匹配 | `- Method=GET,POST` |
| Query | 根据请求中的查询参数进行匹配，可指定参数名和值的正则 | `- Query=version, v1` |
| Header | 根据请求头（Header）进行匹配，可指定头名称和值的正则 | `- Header=X-Request-Id, \d+` |
| Host | 根据请求的 `Host` 头（域名）进行匹配，支持通配符 | `- Host=**.example.com` |
| Cookie | 根据请求中的 Cookie 进行匹配，可指定 Cookie 名和值的正则 | `- Cookie=SESSIONID, ^[A-Za-z0-9]+$` |
| RemoteAddr | 根据客户端的 IP 地址进行匹配，支持 CIDR 格式 | `- RemoteAddr=192.168.1.1/24` |
| After | 判断请求时间是否在指定的时间点之后 | `- After=2024-03-29T10:15:30+08:00[Asia/Shanghai]` |
| Before | 判断请求时间是否在指定的时间点之前 | `- Before=2025-01-01T00:00:00+08:00[Asia/Shanghai]` |
| Between | 判断请求时间是否在两个指定的时间点之间 | `- Between=2024-03-29T08:00:00+08:00, 2024-03-29T18:00:00+08:00` |
| Weight | 用于灰度发布，为同组路由分配权重以实现流量按比例分发 | `- Weight=group1, 8` |

**路由过滤器（Gateway Filter）**

Gateway Filter 是网关中提供的一种过滤器，可以对进入网关的请求和微服务返回的响应进行处理

- 请求与响应头处理

| 过滤器工厂名称 | 说明 | 配置示例 |
| :--------------------- | :----------------- | :----------------------------------------------------------------------- |
| AddRequestHeader | 为原始请求添加一个请求头 | `- AddRequestHeader=X-Request-Foo, Bar` |
| RemoveRequestHeader | 从原始请求中移除一个请求头 | `- RemoveRequestHeader=Cookie` |
| AddResponseHeader | 为响应结果添加一个响应头 | `- AddResponseHeader=X-Response-Foo, Bar` |
| RemoveResponseHeader | 从响应结果中移除一个响应头 | `- RemoveResponseHeader=Sensitive-Header` |
| DedupeResponseHeader | 剔除响应头中重复的值 | `- DedupeResponseHeader=Access-Control-Allow-Credentials, RETAIN_LAST` |
| SetResponseHeader | 修改响应中某个已存在的响应头的值 | `- SetResponseHeader=Content-Type, application/json` |
| SecureHeaders | 为响应添加一系列安全相关的响应头 | `- SecureHeaders` |

- 请求与响应体及参数处理

| 过滤器工厂名称 | 说明 | 配置示例 |
| :----------------------- | :--------------- | :--------------------------------------------------------------- |
| AddRequestParameter | 为原始请求添加一个请求参数 | `- AddRequestParameter=paramName, paramValue` |
| RemoveRequestParameter | 从原始请求中移除一个请求参数 | `- RemoveRequestParameter=debug` |
| ModifyRequestBody | 在转发请求前修改请求体内容 | 仅支持 Java DSL（`RouteLocatorBuilder`）配置，需传入 `RewriteFunction` |
| ModifyResponseBody | 修改响应体的内容 | 仅支持 Java DSL（`RouteLocatorBuilder`）配置，需传入 `RewriteFunction` |

> **说明**：`ModifyRequestBody` 和 `ModifyResponseBody` 需要传入自定义的 `RewriteFunction` 来执行内容改写，**不支持** YAML 快捷语法配置，只能通过 Java DSL（`RouteLocatorBuilder`）配置

- 路径处理

| 过滤器工厂名称 | 说明 | 配置示例 |
| :------------ | :---------------------- | :--------------------------------------------------- |
| PrefixPath | 为原始请求路径添加一个前缀 | `- PrefixPath=/api` |
| StripPrefix | 在转发前截断（剥离）原始请求路径的前几部分 | `- StripPrefix=1` |
| RewritePath | 使用正则表达式重写请求路径 | `- RewritePath=/red/?(?<segment>.*), /$\{segment}` |
| SetPath | 直接修改请求的路径 | `- SetPath=/new/path` |

- 其他功能

| 过滤器工厂名称 | 说明 | 配置示例 |
| :------------------- | :------------------------- | :---------------------------------------- |
| RequestRateLimiter | 使用令牌桶算法对请求进行限流 | `- RequestRateLimiter=...` |
| Retry | 针对特定的响应状态码或方法进行重试 | `- Retry=3, INTERNAL_SERVER_ERROR` |
| SetStatus | 修改响应的 HTTP 状态码 | `- SetStatus=401` |
| RedirectTo | 将请求重定向到指定的 URL | `- RedirectTo=302, https://example.com` |
| RequestSize | 设置允许接收的最大请求体大小 | `- RequestSize=5MB` |
| SaveSession | 在转发请求前强制执行保存 Session 的操作 | `- SaveSession` |

**添加请求头和响应头**

```yaml
# gateway
spring:
  cloud:
    gateway:
      server:
        webflux:
          routes:
            # `-` 声明列表 (数组) 中的一个元素
            - id: user-service # 路由的 ID, 唯一即可
              uri: lb://user-service # Nacos 中注册的服务名
              predicates: # 路由断言, 判断请求是否符合路由规则的条件
                - Path=/user/** # 匹配的路径, 以 /user/ 开头
              filters: # 路由过滤器
                - AddRequestHeader=filter, I am a filter! # 添加请求头
                - AddResponseHeader=filter, I am a response filter! # 添加响应头
            - id: order-service
              uri: lb://order-service
              predicates:
                - Path=/order/**
```

**默认过滤器（Default Filter）**

默认过滤器与路由过滤器的写法和作用完全一致，区别仅在于作用范围：路由过滤器只对当前路由生效，而默认过滤器通过 `default-filters` 配置，对网关中的 **所有路由** 都生效

```yaml
# gateway
spring:
  cloud:
    gateway:
      server:
        webflux:
          routes:
            # `-` 声明列表 (数组) 中的一个元素
            - id: user-service # 路由的 ID, 唯一即可
              uri: lb://user-service # Nacos 中注册的服务名
              predicates: # 路由断言, 判断请求是否符合路由规则的条件
                - Path=/user/** # 匹配的路径, 以 /user/ 开头
              filters: # 路由过滤器
                - AddRequestHeader=filter, I am a filter! # 添加请求头
                - AddResponseHeader=filter, I am a response filter! # 添加响应头
            - id: order-service
              uri: lb://order-service
              predicates:
                - Path=/order/**
          # 默认过滤器
          default-filters:
            - AddRequestHeader=filters, I am a default filter! # 添加请求头
            - AddResponseHeader=filters, I am a response default filter!
```

**全局过滤器（Global Filter）**

全局过滤器的作用也是处理一切进入网关的请求和微服务响应，与 Gateway Filter 作用一样，区别在于 Gateway Filter 通过配置定义，处理逻辑是固定的，而 Global Filter 则是通过代码实现的，可以根据需求自定义处理逻辑

```java
package org.example.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

// 全局过滤器, order 一样时按 GlobalFilter -> defaultFilter -> 路由过滤器 顺序执行
// @Order(-1) // 设置过滤器的执行优先级, 可以通过实现 Ordered 接口代替
@Component
public class AuthorizeFilter implements GlobalFilter, Ordered {
  @Override
  public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
    // GET http://localhost:10010/user/1?authorization=admin
    // 获取请求参数
    ServerHttpRequest request = exchange.getRequest();
    MultiValueMap<String, String> params = request.getQueryParams();
    // 获取 authorization 参数
    String auth = params.getFirst("authorization");
    // 校验
    if ("admin".equals(auth)) {
      // 放行
      return chain.filter(exchange);
    }
    // 禁止访问, 设置状态码并结束处理
    exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
    return exchange.getResponse().setComplete();
  }

  @Override
  public int getOrder() {
    return -1;
  }
}
```

**过滤器执行顺序**

请求进入网关会碰到三类过滤器，分别是默认过滤器、路由过滤器、全局过滤器

- 每一个过滤器都有一个 order 属性，order 值越小，优先级越高，执行顺序越靠前
- 全局过滤器 通过实现 Ordered 接口或 `@Order` 注解来指定 order 值
- 路由过滤器 和 默认过滤器 的 order 值由 Spring 指定，默认是按照声明顺序从 1 递增
- 当过滤器的 order 值相同时，会按照 **全局过滤器（`GlobalFilter`）→ 默认过滤器（`defaultFilter`）→ 路由过滤器** 的顺序执行（`FilteringWebHandler.handle` 会将全局过滤器拼接在路由过滤器之前，排序时保持相对顺序）

### 6.5 跨域问题处理

```yaml
# gateway
spring:
  cloud:
    gateway:
      server:
        webflux:
          # 全局跨域配置
          globalcors:
            cors-configurations:
              '[/**]': # 匹配所有请求
                allowed-origin-patterns:
                  - "http://localhost:8080" # 允许哪些前端域名访问网关
                allowed-methods: [ GET, POST, PUT, DELETE, OPTIONS ]
                allowed-headers: "*" # 允许所有头
                # 允许浏览器前端 JavaScript 访问
                exposed-headers:
                  - filter
                  - filters
                allow-credentials: true # 允许携带 Cookie
                max-age: 1800 # 跨域检测的有效时间, 单位秒
            add-to-simple-url-handler-mapping: true # 允许 CORS 配置应用到未被路由匹配的请求, 例如 OPTIONS 预检请求
```

## 7. 微服务保护（Sentinel）

### 7.1 初识 Sentinel

Sentinel 是阿里巴巴开源的一款微服务流量控制组件。官网地址：<https://sentinelguard.io/zh-cn/index.html>

- Sentinel 具有以下特征：
  - 丰富的应用场景：Sentinel 承接了阿里巴巴近 10 年的双十一大促流量的核心场景，例如秒杀（即突发流量控制在系统容量可以承受的范围），消息削峰填谷，集群流量控制，实时熔断下游不可用应用等
  - 完备的实时监控：Sentinel 同时提供实时的监控功能。您可以在控制台中看到接入应用的单台机器秒级数据，甚至 500 台以下规模的集群的汇总运行情况
  - 广泛的开源生态：Sentinel 提供开箱即用的与其他开源框架/库的整合模块，例如与 Spring Cloud，Dubbo，gRPC 的整合。您只需要引入相应的依赖并进行简单的配置即可快速地接入 Sentinel
  - 完善的 SPI 扩展点：Sentinel 提供简单易用，完善的 SPI 扩展接口。您可以通过实现扩展接口来快速地定制逻辑。例如定制规则管理、适配动态数据源等

**雪崩问题**

微服务调用链路中的某个服务故障，引起整个链路中的所有微服务都不可用，导致雪崩效应

- 解决雪崩问题的常见方式有四种：
  - **超时处理**：设定超时时间，请求超过一定时间没有响应就返回错误信息，不会无休止等待
  - **舱壁模式**：限定每个业务能使用的线程数，避免耗尽整个 tomcat 的资源，因此也叫线程隔离
  - **熔断降级**：由 **断路器** 统计业务执行的异常比例，如果超出阈值则会 **熔断** 该业务，拦截访问该业务的一切请求
  - **流量控制**：限制业务访问的 QPS，避免服务因流量的突增而故障

### 7.2 安装 Sentinel 控制台

- 启动

```bash
java '-Dserver.port=8083' '-Dcsp.sentinel.dashboard.server=localhost:8083' '-Dproject.name=sentinel-dashboard' -jar sentinel-dashboard-1.8.10.jar
```

- 然后访问 `http://127.0.0.1:8083` 即可看到控制台页面，默认的账户和密码都是 sentinel

- 如果要修改 Sentinel 的默认端口，账户，密码，可以通过下列配置：

| 配置项 | 默认值 | 说明 |
| :--------------------------------- | :--------- | :------ |
| server.port | 8080 | 服务端口 |
| sentinel.dashboard.auth.username | sentinel | 默认用户名 |
| sentinel.dashboard.auth.password | sentinel | 默认密码 |

### 7.3 微服务整合 Sentinel

- 在 `order-service` 中引入 Sentinel 依赖：

```xml
<dependency>
  <groupId>com.alibaba.cloud</groupId>
  <artifactId>spring-cloud-starter-alibaba-sentinel</artifactId>
</dependency>
```

- 配置控制台地址：

```yaml
# order-service
# 注意: Sentinel 配置前缀是 spring.cloud.sentinel, 不是顶层 sentinel
spring:
  cloud:
    sentinel:
      transport:
        port: 8719 # 客户端和控制台通信端口
        dashboard: localhost:8083 # Sentinel 控制台地址
      web-context-unify: false # 关闭 Sentinel 对 Web 上下文的统一处理
```

- 访问微服务的任意端点，触发 Sentinel 监控

### 7.4 簇点链路

- 簇点链路：就是项目内的调用链路，链路中 `被监控` 的每个接口就是一个资源。默认情况下 **Sentinel** 会监控 SpringMVC 的每一个端点（Endpoint），因此 SpringMVC 的每一个端点（Endpoint）就是调用链路中的一个资源
- **流控、熔断** 等都是 **针对簇点链路中的资源** 来设置的，因此我们可以点击对应资源后面的按钮来设置规则

### 7.5 流控规则

- 点击资源 `/order/{orderId}` 后面的流控按钮，就可以弹出表单。表单中可以添加流控规则，设置阈值类型 `QPS`，单机阈值 `1`
- 其含义是限制 `/order/{orderId}` 这个资源的单机 `QPS` 为 `1`，即 **每秒只允许 1 次请求**，超出的请求会被拦截并报错

**案例**

- 给 `/order/{orderId}` 这个资源设置流控规则，`QPS` 不能超过 `5`，然后利用 JMeter 测试
  - 设置流控规则：设置阈值类型 `QPS`，单机阈值 `5`
  - JMeter 测试：设置线程数为 `20`，`Ramp-up` 时间为 `2`（QPS 为 10）

#### 7.5.1 流控模式

- 在添加限流规则时，点击高级选项，可以选择三种流控模式：
  - 直接：统计当前资源的请求，触发阈值时对当前资源直接限流，也是默认的模式
  - 关联：统计与当前资源相关的另一个资源，触发阈值时，对当前资源限流
  - 链路：统计从指定链路访问到本资源的请求，触发阈值时，对指定链路限流

**流控模式-关联**

- 使用场景：比如用户支付时需要修改订单状态，同时用户要查询订单。查询和修改操作会争抢数据库锁，产生竞争。业务需求是优先支付和更新订单的业务，因此当修改订单业务触发阈值时，需要对查询订单业务限流
- 设置资源名 `/read`，关联资源 `/write`
  - 当 `/write` 资源访问量触发阈值时，就会对 `/read` 资源限流，避免影响 `/write` 资源

**案例**

- 在 `OrderController` 新建两个端点：`/order/query` 和 `/order/update`，无需实现业务
- 配置流控规则，当 `/order/update` 资源被访问的 `QPS` 超过 `5` 时，对 `/order/query` 请求限流

**小结**

- 满足下面条件可以使用关联模式：
  - 两个有竞争关系的资源
  - 一个优先级较高，一个优先级较低

**流控模式-链路**

链路模式：只针对从指定链路访问到本资源的请求做统计，判断是否超过阈值

- 例如有两条请求链路：
  - `/test1` → `/common`
  - `/test2` → `/common`
- 如果只希望统计从 `/test2` 进入到 `/common` 的请求，则可以这样配置：
  - 设置资源名 `/common`，入口资源 `/test2`

**案例**

- 有查询订单和创建订单业务，两者都需要查询商品。针对从查询订单进入到查询商品的请求统计，并设置限流
  - 在 `OrderService` 中添加一个 `queryGoods` 方法，不用实现业务
  - 在 `OrderController` 中，改造 `/order/query` 端点，调用 `OrderService` 中的 `queryGoods` 方法
  - 在 `OrderController` 中，添加一个 `/order/save` 端点，调用 `OrderService` 中的 `queryGoods` 方法
  - 给 `queryGoods` 方法（资源名 `goods`）设置限流规则，从 `/order/query` 进入时限制 `QPS` 必须小于 `2`

- Sentinel 默认只标记 `Controller` 中的方法为资源，如果要标记其他方法，需要利用 `@SentinelResource` 注解

```java
@SentinelResource("goods")
public void queryGoods() {
  // 调用商品 Service 查询商品
}
```

- Sentinel 默认会将 Controller 方法做 `context` 整合，导致链路模式的流控失效，因此需要关闭 Web 上下文统一处理（即配置 `spring.cloud.sentinel.web-context-unify: false`，已在 7.3 节的 `application.yml` 中配置）

#### 7.5.2 流控效果

- 流控效果是指请求达到流控阈值时应该采取的措施，包括三种：
  - 快速失败：达到阈值后，新的请求会被立即拒绝并抛出 FlowException 异常（默认的处理方式）
  - Warm Up：预热模式，对超出阈值的请求同样是拒绝并抛出异常。但这种模式阈值会动态变化，从一个较小值逐渐增加到最大阈值
  - 排队等待：让所有的请求按照先后次序排队执行，两个请求的间隔不能小于指定时长

**流控效果-Warm Up**

- `Warm Up` 也叫预热模式，是应对服务冷启动的一种方案。请求阈值初始值是 `threshold / coldFactor`，持续指定时长后，逐渐提高到 `threshold` 值。而 `coldFactor` 的默认值是 `3`
- 例如，我设置 `QPS` 的 `threshold` 为 `10`，预热时间为 `5s`，那么初始阈值就是 `10 / 3`，也就是 `3`，然后在 `5s` 后逐渐增长到 `10`

**案例**

给 `/order/{orderId}` 这个资源设置限流，最大 `QPS` 为 `10`，利用 `Warm Up` 效果，预热时长为 `5s`

**流控效果-排队等待**

- 当请求超过 `QPS` 阈值时，`快速失败` 和 `Warm Up` 会拒绝新的请求并抛出异常。而排队等待则是让所有请求进入一个队列中，然后按照阈值允许的时间间隔依次执行。后来的请求必须等待前面执行完成，如果请求预期的等待时间超出最大时长，则会被拒绝
- 例如：`QPS = 5`，意味着每 `200ms` 处理一个队列中的请求，`timeout = 2000`，意味着预期等待超过 `2000ms` 的请求会被拒绝并抛出异常

**案例**

给 `/order/{orderId}` 这个资源设置限流，最大 `QPS` 为 `10`，利用排队的流控效果，超时时长设置为 `5s`

### 7.6 热点规则

#### 7.6.1 热点参数限流

之前的限流是统计访问某个资源的所有请求，判断是否超过 `QPS` 阈值。而 **热点参数限流** 是分别统计 **参数值相同** 的请求，判断是否超过 `QPS` 阈值

- 设置资源名 `hot`，参数索引 `0`，单机阈值 `5`，统计窗口时长 `1s`
- 代表的含义是：对 `hot` 这个资源的 `0` 号参数（第一个参数）做统计，每 `1s` 相同参数值的请求数不能超过 `5`
- 在热点参数限流的高级选项中，可以对部分参数设置例外配置：
  - 设置参数类型 `long`
    - 参数值 `2`，限流阈值 `10`
    - 参数值 `3`，限流阈值 `15`
- 结合上一个配置，这里的含义是对 `0` 号的 `long` 类型参数限流，每 `1s` 相同参数的 `QPS` 不能超过 `5`，有两个例外：
  - 如果参数值是 `2`，则每 `1s` 允许的 `QPS` 为 `10`
  - 如果参数值是 `3`，则每 `1s` 允许的 `QPS` 为 `15`

> **注意**：热点参数限流对默认的 SpringMVC 资源无效，需要利用 `@SentinelResource` 注解标记资源

**案例**

- 给 `OrderController` 的 `getOrderById` 方法添加 `@SentinelResource` 注解将资源命名为 `hot`，并配置 `blockHandler`：

```java
// 热点参数限流
// 注意: 注解资源被限流时不会走 SentinelExceptionHandler, 必须配置 blockHandler, 否则返回 500
@SentinelResource(value = "hot", blockHandler = "hotBlockHandler")
// 流控模式 - 直接
@GetMapping("{orderId}")
public Order getOrderById(@PathVariable("orderId") Long orderId) {
  // 根据 id 查询订单并返回
  return orderService.queryOrderById(orderId);
}

// 限流降级方法: 必须与原方法同参数同返回值, 末尾多一个 BlockException 参数
public Order hotBlockHandler(Long orderId, BlockException e) {
  log.warn("订单查询被 Sentinel 拦截, orderId: {}, 类型: {}", orderId, e.getClass().getSimpleName());
  return null;
}
```

- 给 `hot` 这个资源添加热点参数限流，规则如下：
  - 默认的热点参数规则是每 `1s` 请求量不超过 `2`
  - 给 `2` 这个参数设置例外：每 `1s` 请求量不超过 `4`
  - 给 `3` 这个参数设置例外：每 `1s` 请求量不超过 `10`

### 7.7 熔断规则

- 虽然限流可以尽量避免因高并发而引起的服务故障，但服务还会因为其他原因而故障。而要将这些故障控制在一定范围，避免雪崩，就要靠线程隔离（舱壁模式）和熔断降级手段了
- 不管是线程隔离还是熔断降级，都是对 **客户端（调用方）** 的保护

#### 7.7.1 Feign 整合 Sentinel

Spring Cloud 中，微服务调用都是通过 Feign 来实现的，因此做客户端保护必须整合 Feign 和 Sentinel

- 修改 `order-service` 的 `application.yml` 文件，开启 Feign 的 Sentinel 功能

```yaml
feign:
  sentinel:
    enabled: true # 开启 Feign 的 Sentinel 功能
```

- 给 FeignClient 编写失败后的降级逻辑
  - 方式一：FallbackClass，无法对远程调用的异常做处理
  - 方式二：FallbackFactory，可以对远程调用的异常做处理，我们选择这种

**步骤**

- 在 `feign-api` 项目中定义类，实现 `FallbackFactory`：

```java
@Slf4j
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {
  @Override
  public UserClient create(Throwable throwable) {
    // 创建 UserClient 接口实现类, 实现其中的方法, 编写失败降级的处理逻辑
    return new UserClient() {
      @Override
      public User findById(Long id) {
        // 记录异常信息
        log.error("查询用户异常", throwable);
        // 根据业务需求返回默认的数据, 这里是空用户
        return new User();
      }
    };
  }
}
```

- 在 `feign-api` 项目中的 `DefaultFeignConfiguration` 类中将 `UserClientFallbackFactory` 注册为一个 `Bean`：

```java
@Bean
public UserClientFallbackFactory userClientFallbackFactory() {
  return new UserClientFallbackFactory();
}
```

- 在 `feign-api` 项目中的 `UserClient` 接口中使用 `UserClientFallbackFactory`：

```java
@FeignClient(value = "user-service", fallbackFactory = UserClientFallbackFactory.class)
public interface UserClient {
  @GetMapping("/user/{id}")
  User findById(@PathVariable Long id);
}
```

#### 7.7.2 线程隔离（舱壁模式）

- 线程隔离有两种方式实现：
  - 线程池隔离
    - 优点：支持主动超时，支持异步调用
    - 缺点：线程的额外开销比较大
    - 场景：低扇出
  - 信号量隔离（Sentinel 默认采用）
    - 优点：轻量级，无额外开销
    - 缺点：不支持主动超时，不支持异步调用
    - 场景：高频调用，高扇出

- 在添加限流规则时，可以选择两种 **阈值类型**：
  - **QPS**：每秒的请求数
  - **并发线程数**：该资源能使用的 `tomcat` 线程数的最大值，也就是通过限制线程数量，实现 **舱壁模式**

**案例**

给 UserClient 的查询用户接口设置流控规则，线程数不能超过 2，然后利用 JMeter 测试

#### 7.7.3 熔断降级

熔断降级是解决雪崩问题的重要手段。其思路是由 **断路器** 统计服务调用的异常比例、慢请求比例，如果超出阈值则会 **熔断** 该服务。即拦截访问该服务的一切请求；而当服务恢复时，断路器会放行访问该服务的请求

**熔断策略-慢调用**

- 慢调用比例：业务的响应时长（RT）大于指定时长的请求认定为慢调用请求。在指定时间内，如果请求数量超过设定的最小数量，慢调用比例大于设定的阈值，则触发熔断。例如：
  - 设置 **最大 RT** 为 `500ms`，**比例阈值** 为 `0.5`，**熔断时长** 为 `5s`，**最小请求数** 为 `10`，**统计时长** 为 `10000ms`
  - 解读：`RT` 超过 `500ms` 的调用是慢调用，统计最近 `10000ms` 内的请求，如果请求量超过 `10` 次，并且慢调用比例不低于 `0.5`，则触发熔断，熔断时长为 `5s`，然后进入 `half-open` 状态，放行一次请求做测试

**案例**

给 UserClient 的查询用户接口设置 **熔断规则**，慢调用的 `最大 RT` 为 `50ms`，统计时长为 `1000ms`，最小请求数为 `5`，比例阈值为 `0.4`，熔断时长为 `5s`

提示：演示逻辑已内置在 `user-service` 中，将配置 `user.demo-circuit-breaker: true` 开启即可：

```java
// 熔断演示开关
@Value("${user.demo-circuit-breaker:false}")
private boolean demoCircuitBreaker;

@GetMapping("/user/{id}")
public User getUserById(@PathVariable Long id) {
  if (demoCircuitBreaker) {
    if (id == 1) {
      // id 为 1 时, 触发慢调用
      try {
        TimeUnit.MILLISECONDS.sleep(60);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    } else if (id == 2) {
      throw new RuntimeException("触发异常比例熔断");
    }
  }

  return userService.queryById(id);
}
```

**熔断策略-异常比例、异常数**

- 异常比例或异常数：统计指定时间内的调用，如果调用次数超过指定请求数，并且出现异常的比例达到设定的比例阈值（或超过指定异常数），则触发熔断。例如：
  - 设置 **比例阈值** 为 `0.5`，**熔断时长** 为 `5s`，**最小请求数** 为 `10`，**统计时长** 为 `10000ms`
  - 统计最近 `10000ms` 内的请求，如果请求量超过 `10` 次，并且异常比例不低于 `0.5`，则触发熔断，熔断时长为 `5s`，然后进入 `half-open` 状态，放行一次请求做测试

**案例**

给 UserClient 的查询用户接口设置熔断规则，统计时间为 `1s`，最小请求数量为 `5`，失败阈值比例为 `0.4`，熔断时长为 `5s`

提示：异常统计的演示逻辑已包含在上方代码中，同样开启 `user.demo-circuit-breaker: true` 后，访问 `id=2` 即可触发

### 7.8 授权规则

- 授权规则可以对调用方的来源做控制，有 `白名单` 和 `黑名单` 两种方式
  - **白名单**：来源（origin）在白名单内的调用者允许访问
  - **黑名单**：来源（origin）在黑名单内的调用者不允许访问
- 例如，我们限定只允许从网关来的请求访问 `order-service`，那么 **流控应用** 中就填写网关的名称

- Sentinel 是通过 `RequestOriginParser` 这个接口的 `parseOrigin` 来获取请求的来源的，Spring Boot 3.x/4.x 中该接口位于 `com.alibaba.csp.sentinel.adapter.spring.webmvc_v6x.callback` 包

```java
public interface RequestOriginParser {
  // 从请求 request 对象中获取 origin, 获取方式自定义
  String parseOrigin(HttpServletRequest request);
}
```

- 例如，我们尝试从 `request` 中获取一个名为 `origin` 的请求头，作为 `origin` 的值：

```java
@Component
public class HeaderOriginParser implements RequestOriginParser {
  @Override
  public String parseOrigin(HttpServletRequest request) {
    // 获取请求头
    String origin = request.getHeader("origin");
    // 非空判断
    if (!StringUtils.hasText(origin)) {
      origin = "blank";
    }
    return origin;
  }
}
```

- 我们还需要在 `gateway` 服务中，利用网关的过滤器添加名为 `gateway` 的 `origin` 头

```yaml
# gateway
spring:
  cloud:
    gateway:
      server:
        webflux:
          default-filters:
            - AddRequestHeader=origin, gateway # 添加名为 origin 的请求头, 值为 gateway
```

> **注意**：本学习项目为演示方便使用了 `origin` 作为请求头名称，但浏览器的 CORS 跨域请求会自动携带标准的 `Origin` 请求头（HTTP 头名不区分大小写），且 `AddRequestHeader` 过滤器采用**追加**而非覆盖语义，会导致下游收到冲突值。**生产环境务必改用专用的自定义请求头（例如 `X-Gateway-Origin`）**，并在网关中先清除外部传入的同名请求头后再设置，防止客户端伪造

- 给 `/order/{orderId}` 配置授权规则：
  - 设置 **流控应用** 为 `gateway`，**授权类型** 为 `白名单`

**自定义异常结果**

- 默认情况下，发生 **限流、降级、授权拦截** 时，都会抛出异常到调用方。如果要自定义异常时的返回结果，需要实现 `BlockExceptionHandler` 接口：

```java
public interface BlockExceptionHandler {
  // 处理请求被限流, 降级, 授权拦截时抛出的异常: BlockException
  // Spring Boot 3.x/4.x 使用 webmvc_v6x 适配器, handle 比 2.x 多了一个 resourceName 参数
  void handle(HttpServletRequest request, HttpServletResponse response, String resourceName, BlockException e) throws Exception;
}
```

- `BlockException` 包含很多个子类，分别对应不同的场景：

| 异常 | 说明 |
| :--------------------- | :---------- |
| FlowException | 限流异常 |
| ParamFlowException | 热点参数限流的异常 |
| DegradeException | 降级异常 |
| AuthorityException | 授权规则异常 |
| SystemBlockException | 系统规则异常 |

> **注意**：如果资源通过 `@SentinelResource` 定义并配置了 `blockHandler`（如 7.6 节的 `hot` 资源），被拦截时会优先进入 `blockHandler` 方法，不会再走 `SentinelExceptionHandler`

- 我们在 `order-service` 中定义类，实现 `BlockExceptionHandler` 接口

```java
@Component
public class SentinelExceptionHandler implements BlockExceptionHandler {
  @Override
  public void handle(HttpServletRequest request,
                     HttpServletResponse response,
                     String resourceName,
                     BlockException e) throws Exception {
    String msg = "未知异常";
    int status = 429;

    if (e instanceof FlowException) {
      msg = "请求被限流了!";
    } else if (e instanceof DegradeException) {
      msg = "请求被降级了!";
    } else if (e instanceof ParamFlowException) {
      msg = "热点参数限流!";
    } else if (e instanceof AuthorityException) {
      msg = "请求没有权限!";
      status = 401;
    } else if (e instanceof SystemBlockException) {
      msg = "系统保护限流!";
      status = 503;
    }

    response.setContentType("application/json;charset=utf-8");
    response.setStatus(status);
    response.getWriter().println("{\"message\": \"" + msg + "\", \"status\": " + status + "}");
  }
}
```

### 7.9 规则持久化

#### 7.9.1 规则管理模式

Sentinel 的控制台规则管理有三种模式：

- **原始模式（默认）**：控制台通过 API 将规则直接推送至 Sentinel 客户端（即应用）并保存在内存中，不做任何数据源扩展，服务重启则规则丢失
  - 优点：简单，无任何依赖
  - 缺点：不保证一致性；规则仅存内存，重启即消失，严重不建议用于生产环境
- **Pull 模式**：控制台将规则推送到 Sentinel 客户端，客户端同时扩展写数据源（`WritableDataSource`，将规则持久化到本地文件或 RDBMS）与读数据源（`ReadableDataSource`，定期从本地文件或 RDBMS 轮询拉取并更新本地规则）
  - 优点：简单，无额外第三方依赖；支持规则持久化
  - 缺点：不保证一致性与实时性，轮询过于频繁还会带来性能问题
- **Push 模式**：控制台将规则推送到远程配置中心（如 Nacos，Zookeeper），客户端扩展读数据源（`ReadableDataSource`）并注册监听器实时接收变更推送，具有更好的实时性与一致性保证。**生产环境下一般采用 Push 模式**
  - 优点：支持规则持久化；实时性与一致性好
  - 缺点：需要引入第三方配置中心依赖

#### 7.9.2 实现 Push 模式

**核心原理**

- 客户端：启动从 Nacos **拉取** 规则，监听变更并自动更新
- 控制台：改造后把规则 **推送到 Nacos**（控制台自身内存与 Nacos 双写，客户端只监听 Nacos）
- 流向：Sentinel 控制台 → Nacos（持久化）→ 微服务客户端（内存生效）

**客户端接入（Spring Cloud）**

- 依赖（pom.xml）

```xml
<!-- Nacos 持久化 -->
<dependency>
  <groupId>com.alibaba.csp</groupId>
  <artifactId>sentinel-datasource-nacos</artifactId>
</dependency>
```

- 配置（application.yml）

```yaml
spring:
  cloud:
    sentinel:
      datasource:
        flow:
          nacos:
            server-addr: localhost:8848 # Nacos 地址
            namespace: "" # 命名空间
            data-id: ${spring.application.name}-flow-rules # 配置 ID
            group-id: SENTINEL_GROUP # 分组 ID
            data-type: json # 数据格式
            rule-type: flow # 规则类型, 可选 flow/degrade/system/authority/param-flow
            username: ${NACOS_USERNAME:nacos}
            password: ${NACOS_PASSWORD:root}
        # 熔断降级规则 (可选)
        degrade:
          nacos:
            server-addr: localhost:8848
            namespace: "" # 命名空间
            data-id: ${spring.application.name}-degrade-rules
            group-id: SENTINEL_GROUP
            data-type: json
            rule-type: degrade
            username: ${NACOS_USERNAME:nacos}
            password: ${NACOS_PASSWORD:root}
```

**改造 Sentinel 控制台（关键）**

- 下载源码

```bash
git clone https://github.com/alibaba/Sentinel.git
cd Sentinel/sentinel-dashboard
```

- 修改 `sentinel-dashboard` 源码的 `pom` 文件，将 `sentinel-datasource-nacos` 依赖的 `scope` 去掉

```xml
<dependency>
  <groupId>com.alibaba.csp</groupId>
  <artifactId>sentinel-datasource-nacos</artifactId>
  <!-- <scope>test</scope> -->
</dependency>
```

- 拷贝 `test` 目录下的 `nacos` 文件夹到 `main` 下的 `com.alibaba.csp.sentinel.dashboard.rule` 包
- 修改刚刚拷贝的 `nacos` 包下的 `NacosConfig` 类：

```java
@Configuration
public class NacosConfig {
  @Value("${nacos.server-addr:127.0.0.1:8848}")
  private String serverAddr;

  @Value("${nacos.namespace:}") // 建议留空, 通过启动参数指定
  private String namespace;

  @Value("${nacos.username:nacos}") // 用户名
  private String username;

  @Value("${nacos.password:root}") // 密码
  private String password;

  @Bean
  public Converter<List<FlowRuleEntity>, String> flowRuleEntityEncoder() {
    return JSON::toJSONString;
  }

  @Bean
  public Converter<String, List<FlowRuleEntity>> flowRuleEntityDecoder() {
    return s -> JSON.parseArray(s, FlowRuleEntity.class);
  }

  @Bean
  public ConfigService nacosConfigService() throws Exception {
    Properties properties = new Properties();
    properties.put(PropertyKeyConst.SERVER_ADDR, serverAddr);
    properties.put(PropertyKeyConst.NAMESPACE, namespace);
    properties.put(PropertyKeyConst.USERNAME, username);
    properties.put(PropertyKeyConst.PASSWORD, password);

    return NacosFactory.createConfigService(properties);
  }
}
```

- 修改 `com.alibaba.csp.sentinel.dashboard.controller.v2` 包下的 `FlowControllerV2` 类

```java
@Autowired
@Qualifier("flowRuleDefaultProvider")
private DynamicRuleProvider<List<FlowRuleEntity>> ruleProvider;
@Autowired
@Qualifier("flowRuleDefaultPublisher")
private DynamicRulePublisher<List<FlowRuleEntity>> rulePublisher;

// 改为
@Autowired
@Qualifier("flowRuleNacosProvider")
private DynamicRuleProvider<List<FlowRuleEntity>> ruleProvider;
@Autowired
@Qualifier("flowRuleNacosPublisher")
private DynamicRulePublisher<List<FlowRuleEntity>> rulePublisher;
```

- 修改 `src/main/webapp/resources/app/scripts/directives/sidebar/` 目录下的 `sidebar.html` 文件：

```html
<!--<li ui-sref-active="active" ng-if="entry.appType==0">-->
  <!--<a ui-sref="dashboard.flowV1({app: entry.app})">-->
  <!--<i class="glyphicon glyphicon-filter"></i>&nbsp;&nbsp;流控规则 V1</a>-->
<!--</li>-->

<!-- 改为 -->
<li ui-sref-active="active" ng-if="entry.appType==0">
  <a ui-sref="dashboard.flow({app: entry.app})">
  <i class="glyphicon glyphicon-filter"></i>&nbsp;&nbsp;流控规则 Nacos</a>
</li>
```

- 修改 `src/main/webapp/resources/app/scripts/controllers/` 目录下的 `identity.js` 文件：
  - `FlowServiceV1` → `FlowServiceV2`
  - `/dashboard/flow/` → `/dashboard/v2/flow/`

- 修改 `com.alibaba.csp.sentinel.dashboard.rule.nacos` 包下的 `FlowRuleNacosPublisher` 类：

```java
@Override
public void publish(String app, List<FlowRuleEntity> rules) throws Exception {
  AssertUtil.notEmpty(app, "app name cannot be empty");
  if (rules == null) {
    return;
  }
  // 添加 "json" 参数
  configService.publishConfig(app + NacosConfigUtil.FLOW_DATA_ID_POSTFIX,
    NacosConfigUtil.GROUP_ID, converter.convert(rules), "json");
}
```

- 打包运行

```bash
mvn clean package -DskipTests
java '-Dserver.port=8083' '-Dcsp.sentinel.dashboard.server=localhost:8083' '-Dproject.name=sentinel-dashboard' -jar target/sentinel-dashboard.jar
```
