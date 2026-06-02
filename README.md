# Smart Meeting - 智能会议与资源调度系统 - 后端架构设计说明书

## 1. 项目概述

### 1.1 项目背景

随着企业数字化办公的深入推进，会议室资源、公务车辆资源以及共享办公资源的统一调度需求不断增加。

传统会议预约系统普遍存在以下问题：

- 资源冲突严重
- 缺乏实时通知机制
- 缺乏智能推荐能力
- 缺乏会议执行过程管理
- 缺乏会议纪要智能总结能力

因此设计并实现：**Smart Meeting 企业级智能会议与资源调度系统**

系统采用：
- Spring Cloud Alibaba 微服务架构
- MyBatis Plus
- RabbitMQ
- Redis
- Redisson
- OpenFeign
- WebSocket
- DeepSeek AI

---

### 1.2 项目目标

实现以下核心能力：

#### 用户管理
- 注册、登录、角色控制（管理员/普通用户）
- 职位/部门选择（技术部、产品部、市场部等）
- 个人信息查看、企业名称修改（管理员）

#### 智能会议预约
支持完整生命周期管理：
- 会议创建（含参会人选择）
- 会议修改（调整时间，自动校验冲突）
- 会议取消（待开始或进行中均可）
- 会议签到（组织者先签->参会人后签）
- 会议结束（手动结束或自动超时结束）
- 会议删除（管理员）

#### 资源调度管理
支持统一调度：
- 会议室
- 公务车
- 共享办公空间
- 培训室

#### 智能推荐 + 排队预约
- 按人数、时间、设备智能匹配会议室
- 显示所有匹配会议室及空闲状态
- 被占用的会议室可加入排队
- 系统定时检查，空闲后自动创建会议并通知

#### 实时通知中心
支持：
- WebSocket推送
- 会议邀请通知
- 会议取消通知
- 时间调整通知
- 排队预约成功通知
- 超时释放通知

#### AI会议纪要
接入 DeepSeek API，自动生成：
- 会议摘要
- 决议事项
- Todo任务

---

## 2. 技术架构

### 2.1 技术选型

| 分类 | 技术 |
|------|------|
| 开发语言 | Java 17 |
| 微服务框架 | Spring Cloud Alibaba |
| Web框架 | Spring Boot 3 |
| 服务注册中心 | Nacos（本地部署，端口 8848） |
| 数据库 | MySQL 8（虚拟机 192.168.100.128） |
| ORM框架 | MyBatis Plus |
| 缓存 | Redis 7（虚拟机 192.168.100.128:6380） |
| 分布式锁 | Redisson |
| 消息队列 | RabbitMQ（虚拟机 192.168.100.128:5673） |
| RPC通信 | OpenFeign |
| 网关 | Spring Cloud Gateway（端口 8088） |
| 权限认证 | JWT |
| 实时通信 | WebSocket |
| AI服务 | DeepSeek API |
| 构建工具 | Maven |

### 2.2 系统总体架构

```text
                ┌──────────────┐
                │   Vue3 前端   │
                └──────┬───────┘
                       │
                       ▼
            ┌────────────────────┐
            │ Gateway 网关服务   │
            │     (端口 8088)    │
            └────────────────────┘
                       │
 ┌────────────┬─────────────┬────────────┬────────────┐
 ▼            ▼             ▼            ▼
Auth(8081)  Resource(8082) Booking(8083) Notice(8084)
                                          │
                                    WebSocket
                                          │
                                    通知推送
                       ▼
                 RabbitMQ
                       ▼
                 Report(8085)
                       ▼
                  DeepSeek API
```

---

## 3. 微服务模块划分

### 3.1 项目结构

```text
smart-meeting-cloud
│
├── pom.xml (父POM)
├── sql/init.sql (数据库初始化脚本)
├── common (公共模块: DTO、Entity、工具类、Feign客户端)
├── smart-meeting-gateway (网关: 8088)
├── smart-meeting-auth (认证: 8081)
├── smart-meeting-resource (资源: 8082)
├── smart-meeting-booking (会议预约: 8083)
├── smart-meeting-notice (通知: 8084)
└── smart-meeting-report (报表/AI: 8085)
```

---

## 4. 微服务职责说明

### 4.1 Gateway服务 (端口 8088)

- 统一入口，JWT鉴权
- 路由转发到各微服务
- 跨域配置
- 白名单控制（登录/注册免鉴权）
- 请求头传递用户信息（X-User-Id, X-Tenant-Id, X-User-Role）

### 4.2 Auth服务 (端口 8081)

- **用户管理**：注册、登录、获取用户列表
- **JWT签发**：生成 Access Token
- **企业名称修改**：管理员可修改企业名称

### 4.3 Resource服务 (端口 8082)

- **资源管理**：会议室、公务车、培训室、共享工位的新增/编辑/删除
- **设备管理**：投影仪、白板、麦克风等
- **智能推荐**：按时间、容量、设备匹配，返回所有匹配会议室及可用状态

### 4.4 Booking服务 (端口 8083)

- **会议预约**：创建、取消、调整时间、结束、删除会议
- **分布式锁**：Redisson 防超卖
- **MQ延迟释放**：RabbitMQ 15分钟未签到自动释放
- **参会人管理**：添加参会人、签到记录
- **排队预约**：会议室被占时加入排队，系统自动检查并创建会议
- **通知触发**：通过 Feign 调用 Notice 服务发送通知

### 4.5 Notice服务 (端口 8084)

- **通知中心**：发送邀请、取消、时间调整、系统公告
- **WebSocket推送**：支持多终端实时通知

### 4.6 Report服务 (端口 8085)

- **数据分析**：统计会议数量、会议室利用率、签到率
- **时间轴看板**：飞书式 Timeline Board
- **AI摘要**：调用 DeepSeek API 生成会议总结

---

## 5. 数据库设计

### 5.1 数据库概览

- **数据库名称**：`smart_meeting_cloud`
- **字符集**：`utf8mb4`
- **排序规则**：`utf8mb4_general_ci`

### 5.2 数据库ER图

```text
sys_user
    │
    ├── biz_meeting (组织者)
    │
res_resource
    │
    ├── rel_room_device
    │       └── res_device
    │
    ├── biz_meeting (会议室)
    │
    └── res_booking (资源占用)
            │
            └── biz_meeting

biz_meeting
    ├── biz_meeting_attendee
    ├── biz_meeting_sign
    ├── biz_meeting_minutes
    └── sys_notice

biz_booking_queue (预约排队表)
```

### 5.3 表结构

#### sys_user (用户表)

```sql
CREATE TABLE `sys_user` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `tenant_id` bigint(20) NOT NULL DEFAULT 1,
  `username` varchar(50) NOT NULL,
  `password` varchar(100) NOT NULL,
  `nickname` varchar(50) DEFAULT NULL,
  `email` varchar(100) DEFAULT NULL,
  `phone` varchar(20) DEFAULT NULL,
  `avatar` varchar(255) DEFAULT NULL,
  `department` varchar(100) DEFAULT NULL,
  `role` varchar(20) NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

**角色设计**：`ADMIN` 管理员 / `USER` 普通员工

#### res_resource (资源表)

```sql
CREATE TABLE `res_resource` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `tenant_id` bigint(20) NOT NULL DEFAULT 1,
  `name` varchar(100) NOT NULL,
  `type` varchar(20) NOT NULL,
  `capacity` int(11) DEFAULT 0,
  `location` varchar(200) DEFAULT NULL,
  `status` tinyint(4) DEFAULT 1,
  PRIMARY KEY (`id`)
);
```

**资源类型**：`ROOM` 会议室 / `CAR` 公务车 / `TRAINING` 培训室 / `DESK` 共享工位

#### res_device (设备表)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint | 主键 |
| tenant_id | bigint | 租户ID |
| name | varchar(50) | 设备名称 |
| code | varchar(30) | 设备编码 |

#### rel_room_device (会议室设备关联表)

会议室与设备多对多关系。

#### res_booking (资源占用流水表)

```sql
CREATE TABLE `res_booking` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `tenant_id` bigint(20) NOT NULL DEFAULT 1,
  `resource_id` bigint(20) NOT NULL,
  `start_time` datetime NOT NULL,
  `end_time` datetime NOT NULL,
  `biz_type` varchar(20) NOT NULL,
  `biz_id` bigint(20) NOT NULL,
  `status` tinyint(4) DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_timeline_check` (`resource_id`,`start_time`,`end_time`,`status`)
);
```

**状态**：0 占用中 / 1 已结束 / 2 已释放

#### biz_meeting (会议主表)

```sql
CREATE TABLE `biz_meeting` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `tenant_id` bigint(20) NOT NULL DEFAULT 1,
  `title` varchar(150) NOT NULL,
  `content` text,
  `organizer_id` bigint(20) NOT NULL,
  `room_id` bigint(20) NOT NULL,
  `start_time` datetime NOT NULL,
  `end_time` datetime NOT NULL,
  `check_in_status` tinyint(4) DEFAULT 0,
  `status` tinyint(4) DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);
```

**会议状态机**：
```text
0(待开始) → 1(进行中) → 2(已结束)
     ↘__________↗
     取消/超时释放 → 2(已结束)
```

#### biz_meeting_attendee (参会人表)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint | 主键 |
| tenant_id | bigint | 租户ID |
| meeting_id | bigint | 会议ID |
| user_id | bigint | 用户ID |
| sign_status | tinyint | 0未签到 1已签到 |
| sign_time | datetime | 签到时间 |

#### biz_meeting_sign (签到流水表)

记录每次签到行为（用户、时间、IP），用于审计追踪。

#### biz_meeting_minutes (会议纪要表)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint | 主键 |
| meeting_id | bigint | 会议ID（唯一） |
| content | text | 原始记录 |
| ai_summary | text | AI生成摘要 |

#### sys_notice (通知表)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint | 主键 |
| tenant_id | bigint | 租户ID |
| title | varchar(150) | 通知标题 |
| notice_type | varchar(30) | MEETING_INVITE/CANCEL/UPDATE/RELEASE/SYSTEM_NOTICE |
| content | text | 通知内容 |
| target_user_id | bigint | 目标用户 |
| is_read | tinyint | 0未读 1已读 |

#### biz_booking_queue (预约排队表)

```sql
CREATE TABLE `biz_booking_queue` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `tenant_id` bigint(20) NOT NULL DEFAULT 1,
  `room_id` bigint(20) NOT NULL,
  `title` varchar(150) NOT NULL,
  `content` text,
  `organizer_id` bigint(20) NOT NULL,
  `start_time` datetime NOT NULL,
  `end_time` datetime NOT NULL,
  `attendee_ids` varchar(500) DEFAULT NULL,
  `status` tinyint(4) DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);
```

**状态**：0 排队中 / 1 已预约 / 2 已取消

---

## 6. 核心业务流程

### 6.1 会议预约流程

```text
用户提交预约 → 获取分布式锁 → 校验时间冲突 → 创建会议
→ 创建资源占用 → 创建参会人 → MQ延迟消息(15min后检查签到)
→ Feign调用Notice服务发送邀请通知 → 返回会议ID
```

### 6.2 签到流程

```text
组织者签到(开始会议) → 会议状态变为"进行中"
    ↓
参会人签到(需等待组织者先签) → 状态变为"已签到"
```

### 6.3 排队预约流程

```text
用户点击"排队预约" → 填写会议信息 → 加入排队表
    ↓
系统每分钟检查 → 会议室空闲?
    ├─ 是 → 自动创建会议 → 发送通知给参会人
    └─ 否 → 等待下次检查
```

### 6.4 时间冲突判定

```sql
SELECT COUNT(1) FROM res_booking
WHERE resource_id = #{resourceId}
AND start_time < #{endTime}
AND end_time > #{startTime}
AND status = 0
```

---

## 7. 核心接口列表

### 认证中心 (Auth)

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/auth/login | 用户登录 |
| POST | /api/auth/register | 用户注册 |
| GET | /api/auth/current-user | 获取当前用户信息 |
| GET | /api/auth/users | 获取用户列表（参会人选择用） |
| PUT | /api/auth/tenant-name | 修改企业名称（管理员） |

### 资源中心 (Resource)

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/resource/list | 按类型获取资源列表 |
| GET | /api/resource/room/{id} | 资源详情 |
| GET | /api/resource/device/list | 设备列表 |
| POST | /api/resource/smart-recommend | 智能推荐会议室 |
| POST | /api/resource/add | 新增资源（管理员） |
| PUT | /api/resource/update | 更新资源（管理员） |
| DELETE | /api/resource/delete/{id} | 删除资源（管理员） |

### 会议中心 (Booking)

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/booking/create | 创建会议 |
| GET | /api/booking/my | 获取我的会议列表 |
| GET | /api/booking/detail/{id} | 会议详情 |
| POST | /api/booking/cancel/{id} | 取消会议 |
| POST | /api/booking/check-in/{id} | 组织者签到 |
| POST | /api/booking/attendee-sign/{id} | 参会人签到 |
| GET | /api/booking/sign-status/{id} | 签到状态 |
| PUT | /api/booking/update-time/{id} | 调整会议时间 |
| POST | /api/booking/end/{id} | 结束会议 |
| DELETE | /api/booking/delete/{id} | 删除会议（管理员） |
| POST | /api/booking/queue | 加入排队预约 |
| GET | /api/booking/my-queues | 获取我的排队列表 |

### 通知中心 (Notice)

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/notice/list | 通知列表 |
| GET | /api/notice/unread | 未读通知 |
| GET | /api/notice/unread/count | 未读数 |
| PUT | /api/notice/read/{id} | 标记已读 |
| PUT | /api/notice/read-all | 全部已读 |
| DELETE | /api/notice/{id} | 删除通知 |

### 报表 & 纪要 (Report)

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/report/room-utilization | 会议室利用率 |
| GET | /api/report/department-statistics | 部门会议统计 |
| GET | /api/report/monthly-trend | 月度趋势 |
| GET | /api/report/feishu-style/timeline | 时间轴排程 |
| POST | /api/minutes/create | 创建/更新纪要 |
| GET | /api/minutes/detail/{id} | 纪要详情 |
| POST | /api/minutes/ai-summary/{id} | AI生成摘要 |

---

## 8. 部署架构

### 8.1 组件分布

| 组件 | 位置 | 端口 |
|------|------|------|
| Nacos | 本地 (127.0.0.1) | 8848 |
| MySQL | 虚拟机 (192.168.100.128) | 3306 |
| Redis | 虚拟机 (192.168.100.128) | 6380 |
| RabbitMQ | 虚拟机 (192.168.100.128) | 5673 (管理:15673) |
| Gateway | 本地 | 8088 |
| Auth | 本地 | 8081 |
| Resource | 本地 | 8082 |
| Booking | 本地 | 8083 |
| Notice | 本地 | 8084 |
| Report | 本地 | 8085 |
| Web | 本地 | 3000 |

### 8.2 启动顺序

1. 启动基础设施：Nacos → MySQL → Redis → RabbitMQ
2. 启动微服务：Gateway → Auth → Resource → Booking → Notice → Report
3. 启动前端：npm run dev

---

## 9. 项目成果

- ✅ 实现企业级单租户会议调度架构
- ✅ 支持会议室秒级预约抢占（分布式锁）
- ✅ 支持自动释放空占资源（MQ延迟消息）
- ✅ 支持多终端实时通知（WebSocket）
- ✅ 支持AI会议纪要生成（DeepSeek）
- ✅ 支持飞书级时间轴排程展示
- ✅ 支持排队预约机制
- ✅ 支持微服务架构横向扩展

---

# 文档版本信息

```text
项目名称: Smart Meeting - 智能会议与资源调度系统
文档版本: V2.0
编写日期: 2026-06-02
架构模式: Spring Cloud Alibaba 微服务架构（单租户）
数据库: MySQL 8.0
缓存: Redis 7
消息队列: RabbitMQ
AI能力: DeepSeek API
前端: Vue3 + Element Plus
后端: Spring Boot 3 + Java 17
```
