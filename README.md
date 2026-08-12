# PulseTicket

面向限量活动的并发安全票务预订 API。项目重点不是“做一个增删改查票务系统”，而是展示 Java 后端岗位常见的库存竞争、请求重试、事务一致性、鉴权、数据库迁移和可观测性问题如何落地解决。

## 核心能力

- 基于 JPA `@Version` 的乐观锁防止并发超卖，冲突请求返回可重试的 `409 CONCURRENT_UPDATE`。
- 使用 `Idempotency-Key + userId` 唯一约束处理客户端重试，同一请求不会重复扣减库存或重复创建订单。
- 在同一数据库事务中写入预订记录、扣减库存和 Outbox 事件，避免业务提交成功但消息丢失的双写问题。
- 使用 Spring Security Resource Server + HMAC JWT 实现用户和管理员权限隔离。
- Flyway 管理 PostgreSQL/H2 表结构，Actuator + Prometheus 暴露健康检查和指标。
- Java 21 虚拟线程驱动并发测试，验证最后一张票在竞争下只会成功一次。

## 技术栈

`Java 21` · `Spring Boot 4.1` · `Spring Security 7` · `Spring Data JPA` · `Hibernate 7` · `PostgreSQL 17` · `Flyway 12` · `H2` · `Micrometer/Prometheus` · `Maven` · `Docker Compose` · `GitHub Actions`

## 架构

```mermaid
flowchart LR
    Client["Client"] -->|"JWT + Idempotency-Key"| API["Reservation API"]
    API --> Security["Spring Security"]
    API --> Service["Transactional service"]
    Service --> Inventory["TicketEvent + optimistic lock"]
    Service --> Reservation["Reservation + unique idempotency key"]
    Service --> Outbox["Transactional Outbox"]
    Inventory --> DB[("PostgreSQL")]
    Reservation --> DB
    Outbox --> DB
    API --> Metrics["Actuator / Prometheus"]
```

项目当前采用模块化单体保持本地运行简单，领域与 Outbox 边界已经分离，可将事件中继和通知消费者独立部署，而无需先引入无法演示的“伪微服务”。

## 本地运行

无需安装数据库即可使用 H2 启动：

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot"
mvn spring-boot:run
```

生产式 PostgreSQL 运行方式：

```powershell
mvn clean package
docker compose up --build
```

本机未安装 Docker 时仍可运行 H2 模式和全部自动化测试。

## API 演示

获取管理员令牌：

```powershell
$login = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login `
  -ContentType 'application/json' -Body '{"username":"admin","password":"demo123"}'
$headers = @{ Authorization = "Bearer $($login.accessToken)" }
```

创建活动并预订：

```powershell
$event = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/events `
  -Headers $headers -ContentType 'application/json' `
  -Body '{"name":"Java Backend Meetup","capacity":100}'

$headers['Idempotency-Key'] = 'demo-request-001'
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/events/$($event.id)/reservations" `
  -Headers $headers -ContentType 'application/json' -Body '{"quantity":2}'
```

使用相同 `Idempotency-Key` 再次请求会返回同一预订，不会再次扣库存。

## 测试

```powershell
mvn verify
```

测试覆盖：

- 幂等重放不重复扣库存、不重复写 Outbox。
- 库存不足时整个事务回滚。
- 两个虚拟线程竞争最后一张票时仅一个成功，最终库存不会变为负数。

## 关键设计取舍

1. **乐观锁而非全局分布式锁：** 数据库版本字段提供明确的一致性边界，冲突可观测且客户端能安全重试。热点极高时可在入口增加排队或令牌桶，但不牺牲数据库最终约束。
2. **事务 Outbox 而非同步发消息：** 业务状态与事件在同一事务提交，独立 relay 可按 `published_at` 拉取并投递 Kafka/RabbitMQ。
3. **模块化单体优先：** 项目规模下先保证可测试和可运行，拆服务依据吞吐、团队和部署边界，而不是为了在简历中堆“微服务”关键词。

## 可继续演进

- Outbox relay + Kafka 消费者与消费幂等表。
- Redis 限流、热点活动缓存和库存预热。
- PostgreSQL Testcontainers 集成测试与 k6 压测报告。
- OpenTelemetry Trace 串联入口、数据库与消息中继。

## License

MIT
