# Smart Meeting - 智能会议与资源调度系统 - 前端架构设计说明书

## 1. 项目简介

Smart Meeting 前端采用 Vue3 + Element Plus 构建，实现会议预约、会议签到、资源管理、智能推荐、排队预约、实时通知、AI会议纪要、数据分析看板以及飞书式时间轴排程等核心业务功能。

系统通过 Spring Cloud Gateway（端口 8088）统一访问后端微服务，通过 JWT 实现身份认证，通过 WebSocket 实现实时消息推送。

---

## 2. 技术栈

| 技术 | 版本 |
|------|------|
| Vue | 3.x |
| Vue Router | 4.x |
| Element Plus | 2.x |
| JavaScript | ES6+ |
| Pinia | 2.x |
| Axios | 原生 |
| WebSocket | 原生 |
| ECharts | 5.x |
| Dayjs | 1.x |
| Vite | 5.x |

---

## 3. 前端工程结构

```text
smart-meeting-ui
│
├── index.html
├── package.json
├── vite.config.js
│
├── src
│   ├── main.js                    # 入口文件：注册Element Plus/图标/路由/Store
│   ├── App.vue                    # 根组件：恢复登录状态、初始化WebSocket
│   │
│   ├── assets
│   │   └── main.css               # 全局样式（主题色、布局、动画）
│   │
│   ├── api
│   │   ├── auth.js                # 认证相关API
│   │   ├── booking.js             # 会议预约相关API
│   │   ├── resource.js            # 资源管理相关API
│   │   ├── notice.js              # 通知中心相关API
│   │   ├── report.js              # 报表/时间轴相关API
│   │   └── minutes.js             # 会议纪要相关API
│   │
│   ├── router
│   │   └── index.js               # 路由配置（含路由守卫）
│   │
│   ├── store
│   │   ├── user.js                # 用户状态（token/角色/昵称等）
│   │   ├── notice.js              # 通知状态（未读数量/列表）
│   │   └── meeting.js             # 会议状态（当前会议/列表）
│   │
│   ├── utils
│   │   ├── request.js             # Axios封装（JWT携带/异常处理）
│   │   └── websocket.js           # WebSocket管理（断线重连/心跳）
│   │
│   ├── components
│   │   └── CreateMeetingForm.vue   # 创建会议表单组件
│   │
│   └── views
│       ├── Layout.vue             # 主布局（侧边栏+顶部栏+内容区）
│       ├── Login.vue              # 登录/注册页
│       ├── MeetingList.vue        # 我的会议列表
│       ├── MeetingDetail.vue      # 会议详情
│       ├── MeetingSign.vue        # 会议签到
│       ├── SmartRecommend.vue     # 智能推荐
│       ├── ResourceList.vue       # 资源中心
│       ├── NoticeCenter.vue       # 通知中心
│       ├── TimelineBoard.vue      # 时间轴排程
│       ├── ReportDashboard.vue    # 数据看板
│       ├── MinutesEditor.vue      # 会议纪要编辑
│       └── MinutesDetail.vue      # 纪要详情
```

---

## 4. 页面功能详情

### 4.1 登录页 (Login.vue)

**功能**：
- 登录/注册切换
- 注册含：用户名、昵称、密码、邮箱、职位/部门（下拉选择）
- 自动跳转首页、Token持久化

**接口**：
```
POST /api/auth/login
POST /api/auth/register
```

### 4.2 主布局 (Layout.vue)

**功能**：
- 深色侧边栏 + 白色顶部栏
- 侧边栏菜单（我的会议/智能推荐/资源中心/时间轴/通知中心/数据看板）
- 底部用户信息（头像/昵称/企业），下拉菜单（个人信息/退出登录）
- 顶部栏：面包屑导航 + 通知铃铛（未读小红点） + 企业名称/角色/用户名标签
- 个人信息对话框（用户名/账号/角色/部门/企业），管理员可修改企业名称

### 4.3 会议管理页 (MeetingList.vue)

**功能**：
- 统计卡片：全部 / 我创建的 / 我参加的 / 排队中
- 筛选标签：全部 / 我创建的 / 我参加的 / 排队中 / 待开始 / 进行中 / 已结束
- 会议表格：主题、角色（创建者/参与人）、时间、状态、签到、操作
- 操作按钮：详情、签到、取消、删除（管理员）
- 排队中列表：展示排队会议标题/时间/状态
- 预约会议按钮 → 弹出创建会议对话框

**接口**：
```
GET  /api/booking/my
GET  /api/booking/my-queues
POST /api/booking/create
POST /api/booking/cancel/{id}
DELETE /api/booking/delete/{id}
```

### 4.4 会议详情页 (MeetingDetail.vue)

**功能**：
- 左侧：会议标题、状态标签、基本信息（组织者/时间/会议室/容量/签到/创建时间）、会议内容、会议纪要
- 右侧快捷操作（根据身份和状态显示不同按钮）：
  - 组织者-待开始：开始签到、取消会议、调整时间、AI生成摘要
  - 组织者-进行中：结束会议、取消会议、调整时间、AI生成摘要
  - 参会人-进行中：参会签到、AI生成摘要
- 参会人员列表：头像、昵称、部门、签到状态

**接口**：
```
GET  /api/booking/detail/{id}
GET  /api/minutes/detail/{id}
POST /api/booking/cancel/{id}
POST /api/booking/check-in/{id}
POST /api/booking/attendee-sign/{id}
POST /api/booking/end/{id}
PUT  /api/booking/update-time/{id}
POST /api/minutes/ai-summary/{id}
```

### 4.5 会议签到页 (MeetingSign.vue)

**功能**：
- 组织者签到 → 会议开始
- 参会人签到（需等组织者先签）
- 签到结果展示

### 4.6 智能推荐页 (SmartRecommend.vue)

**功能**：
- 左侧筛选：参会人数、开始/结束时间、所需设备
- 右侧推荐结果：显示所有匹配会议室（容量/位置）
- 每个会议室标注"空闲"（绿色）或"使用中"（红色）
- 空闲 → 一键预约（含参会人选择）
- 使用中 → 排队预约（填写主题/内容/参会人后加入排队）
- 预约失败自动提示是否加入排队

**接口**：
```
POST /api/resource/smart-recommend
POST /api/booking/create
POST /api/booking/queue
```

### 4.7 资源中心 (ResourceList.vue)

**功能**：
- 资源类型切换：会议室🏢 / 公务车🚗 / 培训室📚 / 共享工位💺
- 卡片展示：名称、容量、位置、状态、图标（按类型区分）
- 管理员操作：新增（弹窗表单）、编辑、删除
- 设备清单表格

**接口**：
```
GET  /api/resource/list?type=ROOM
GET  /api/resource/device/list
POST /api/resource/add
PUT  /api/resource/update
DELETE /api/resource/delete/{id}
```

### 4.8 通知中心 (NoticeCenter.vue)

**功能**：
- 通知列表：图标📅邀请/❌取消/🕐时间调整/🔓释放/📢公告
- 未读标记（蓝底）、已读管理、全部已读、删除

### 4.9 会议纪要 (MinutesEditor.vue / MinutesDetail.vue)

**功能**：
- 编辑：录入会议内容 → 保存 → AI生成摘要
- 详情：查看原始记录 + AI结构化摘要

### 4.10 时间轴排程 (TimelineBoard.vue)

**功能**：
- 飞书式全天排程视图
- 左侧会议室名 + 利用率
- 右侧24小时时间轴 + 会议条块
- 当天显示红色当前时间线
- 已结束会议灰色显示
- 点击会议块弹出详情抽屉

### 4.11 数据看板 (ReportDashboard.vue)

**功能**：
- 统计概览：总会议数、平均利用率、本月会议
- ECharts 图表：会议室利用率（柱状图）、部门会议统计（饼图）、月度趋势（折线图）

---

## 5. 路由设计

```text
/login                   登录页
/meeting                 我的会议
/meeting/detail/:id     会议详情
/meeting/sign/:id       会议签到
/recommend              智能推荐
/resource               资源中心
/notice                 通知中心
/timeline               时间轴
/report                 数据看板
/minutes/edit/:id       纪要编辑
/minutes/detail/:id     纪要详情
```

---

## 6. 状态管理 (Pinia)

### userStore
- token, userId, tenantId, role, nickname, tenantName
- isLoggedIn, isAdmin (computed)
- login(), register(), fetchCurrentUser(), logout()

### noticeStore
- notices, unreadCount
- setNotices(), addNotice(), markRead(), markAllRead()

### meetingStore
- meetings, currentMeeting
- setMeetings(), setCurrentMeeting()

---

## 7. WebSocket 通知

- 连接地址：`ws://localhost:8084/ws/notice/{userId}`（通过 Vite 代理）
- 支持类型：MEETING_INVITE / MEETING_CANCEL / MEETING_UPDATE / MEETING_RELEASE / SYSTEM_NOTICE
- 断线重连（最多10次）、心跳检测（30秒）

---

## 8. UI 设计特点

- 主题色：`#4361ee`（靛蓝）→ `#7209b7`（紫色）渐变
- 深色侧边栏 `#1a1a2e`，白色内容区 `#f0f2f5`
- 圆角卡片设计（12px），悬浮阴影动效
- 平滑过渡动画（fade/slide）
- 响应式布局（支持移动端）

---

## 文档版本信息

```text
项目名称: Smart Meeting - 智能会议与资源调度系统
文档版本: V2.0
前端框架: Vue3 + Element Plus
编写日期: 2026-06-02
对应后端版本: Backend V2.0
```
