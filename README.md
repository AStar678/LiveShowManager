# LiveShowManage - 高性能主播打赏实时排行榜

> **JavaEE 架构与应用第二次作业**
>
> 这是一个基于 Spring Boot 的高性能后端应用，旨在处理海量（5000万+）流水数据。在**不使用 Redis 等外部缓存中间件**的前提下，实现了**纳秒级响应**的 Top 50 主播打赏金额排行查询，并具备**断点续传**与**容灾恢复**能力。

---

## 📖 目录
1. [项目特性](#-项目特性)
2. [核心架构设计](#-核心架构设计)
3. [技术栈](#-技术栈)
4. [数据库构建](#-数据库构建)



---

## ✨ 项目特性

* **高性能查询**：API 接口读取内存镜像，响应时间不受数据量级影响。
* **接口级缓存**：基于 **Spring AOP** 实现 1 分钟接口缓存，降低高并发下的计算压力。
* **流式异步处理**：后台守护线程以批处理方式读取源数据，实时累加，避免全表扫描。
* **无 Redis 依赖**：完全利用 JVM 堆内存（`ConcurrentHashMap`）实现聚合计算。
* **容灾与一致性**：基于数据库事务的“断点续传”机制。系统异常崩溃（Crash）后，重启可自动从上次断点继续处理，保证数据**不丢、不重、不错**。
* **启动预热**：服务启动时自动加载历史统计数据，确保接口即刻可用。

---

## 🏗 核心架构设计

### 1. 分层架构
严格遵循 **JavaEE 三层架构** 与 **MVC 模式**：
* **Controller**: `RewardController` (仅负责 RESTful 接口暴露)
* **Service**: `RewardServiceImpl` (核心业务：异步线程、内存计算、事务控制)
* **Dao**: `RewardDao` (MyBatis 数据访问)

### 2. 异步处理与内存镜像
* **写路径**：后台线程不断从 `shower_reward_record` 读取新数据 -> 更新内存 Map -> 事务更新数据库结果表与进度表。
* **读路径**：前端请求 -> AOP 拦截(缓存) -> 读取 Service 层维护的 Top 50 内存列表 -> 返回 JSON。

### 3. 异常恢复机制
利用 `data_sync_progress` 表记录处理进度。
> **原子性保证**：`UPDATE shower_stats` (结果) 和 `UPDATE data_sync_progress` (进度) 在同一个 `@Transactional` 事务中提交。若中途断电，事务回滚，进度 ID 不变，重启后会自动重跑该批次数据。

---

## 🛠 技术栈

* **开发语言**: Java 17
* **框架**: Spring Boot 3.2.0
* **数据库**: MySQL 8.0
* **构建工具**: Maven

---

## 🗄 数据库构建

请在 MySQL 中创建数据库 `LiveShowManage` 并执行以下 SQL：

```sql
CREATE DATABASE IF NOT EXISTS `LiveShowManage` DEFAULT CHARACTER SET utf8mb4;
USE `LiveShowManage`;

-- 1. 源数据表 (题目要求：存储5000万+流水)
CREATE TABLE IF NOT EXISTS `shower_reward_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `shower_id` BIGINT NOT NULL COMMENT '被打赏的对象ID',
  `tipper_id` BIGINT NOT NULL COMMENT '打赏人ID',
  `amount` DECIMAL(18, 2) NOT NULL COMMENT '打赏金额',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_id` (`id`) -- 优化流式读取
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. 结果聚合表 (用于存储每个主播的汇总金额)
CREATE TABLE IF NOT EXISTS `shower_stats` (
  `shower_id` BIGINT NOT NULL COMMENT '主播ID',
  `total_amount` DECIMAL(20, 2) NOT NULL DEFAULT 0.00,
  PRIMARY KEY (`shower_id`),
  INDEX `idx_amount` (`total_amount` DESC) -- 优化 TopN 排序
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. 断点进度表 (用于容灾恢复)
CREATE TABLE IF NOT EXISTS `data_sync_progress` (
  `id` INT NOT NULL PRIMARY KEY,
  `last_processed_id` BIGINT NOT NULL DEFAULT 0,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 初始化进度 (必须执行)
INSERT IGNORE INTO `data_sync_progress` (`id`, `last_processed_id`) VALUES (1, 0);
```

## ⚙ 配置与运行

### 1. 后端配置
请修改项目资源目录下的配置文件 `src/main/resources/application.yml`：

```yaml
server:
  port: 

spring:
  application:
    name: LiveShowManage
  datasource:
    # 数据库连接 URL
    # rewriteBatchedStatements=true 对你的批量插入性能至关重要，请勿删除
    url: jdbc:mysql://localhost:3306/LiveShowManage?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=GMT%2B8&rewriteBatchedStatements=true
    username: root
    # 你的数据库密码
    password: ""
    driver-class-name: com.mysql.cj.jdbc.Driver

mybatis:
  configuration:
    # 开启驼峰命名转换 (数据库 shower_id -> Java showerId)
    # 如果不开启，查出来的数据全是 null
    map-underscore-to-camel-case: true

# 日志配置 (配合Python脚本生成的包名 com.bjtu.homework)
logging:
  level:
    com:
      bjtu:
        homework: INFO

```

### 2.前端运行
用浏览器打开demo.html文件