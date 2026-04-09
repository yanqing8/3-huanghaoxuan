# 图书馆预约管理小程序

基于 **微信小程序 + Spring Boot** 的图书馆综合预约管理系统，支持进馆预约、自习室座位预约、活动讲座预约等功能。

## 项目结构

```
├── LibOrder/                  # 微信小程序前端
│   ├── miniprogram/           # 小程序主体代码
│   │   ├── projects/A00/      # 业务页面（首页、资讯、预约、自习室、个人中心）
│   │   ├── pages/admin/       # 后台管理页面
│   │   ├── cmpts/             # 公共组件
│   │   ├── tpls/              # 页面模板
│   │   ├── behavior/          # 页面行为逻辑
│   │   ├── biz/               # 业务逻辑层
│   │   ├── helper/            # 工具类库
│   │   └── setting/           # 配置文件
│   └── cloudfunctions/        # 云函数（已弃用，后端迁移至 Spring Boot）
│
├── LibOrder-java/             # Spring Boot 后端
│   └── src/main/
│       ├── java/cn/intgold/liborder/
│       │   ├── config/        # 配置类（JWT、跨域、微信等）
│       │   ├── controller/    # 控制器
│       │   ├── entity/        # 数据库实体
│       │   ├── mapper/        # MyBatis-Plus Mapper
│       │   ├── service/       # 业务服务层
│       │   └── util/          # 工具类
│       └── resources/
│           ├── application.yml   # 应用配置
│           └── liborder.sql      # 数据库初始化脚本
```

## 功能模块

### 用户端（小程序前台）
- **首页**：功能导航入口，最新资讯展示
- **本馆动态**：图书馆新闻公告
- **服务指南**：图书馆使用指南
- **进馆预约**：按日期和时段预约进馆
- **活动讲座**：在线报名参加图书馆活动和讲座
- **自习室预约**：选择自习室 → 选择日期 → 选择时段 → 选择空闲座位完成预约
- **活动日历**：日历视图展示所有活动和预约安排
- **个人中心**：查看我的预约记录、修改个人资料

### 管理端（小程序后台）
- **活动/预约管理**：创建和管理预约项目、审核签到
- **自习室管理**：创建自习室、批量添加座位、设置可预约日期和时段
- **内容管理**：发布和编辑资讯文章
- **用户管理**：查看注册用户信息
- **系统设置**：编辑关于我们、联系方式等

## 技术栈

| 层级 | 技术 |
|------|------|
| 前端 | 微信小程序原生开发（WXML + WXSS + JavaScript） |
| 后端 | Spring Boot 3.2 + Java 17 |
| 数据库 | MySQL 5.7+ |
| ORM | MyBatis-Plus 3.5 |
| 认证 | JWT（用户端 + 管理端双 Token 体系） |
| 微信对接 | 小程序登录（code2session）、手机号获取 |

## 数据库说明

数据库共 13 张表：

| 表名 | 说明 |
|------|------|
| ax_admin | 管理员账户 |
| ax_user | 注册用户 |
| ax_meet | 预约/活动项目 |
| ax_meet_temp | 预约时段模板 |
| ax_day | 预约日期配置 |
| ax_join | 用户预约记录 |
| ax_study_room | 自习室 |
| ax_study_seat | 自习室座位 |
| ax_study_day | 自习室可预约日期 |
| ax_study_booking | 自习座位预约记录 |
| ax_news | 资讯文章 |
| ax_setup | 系统设置 |
| ax_log | 管理员操作日志 |

初始化 SQL 文件位于 `LibOrder-java/src/main/resources/liborder.sql`。

## 环境要求

- JDK 17+
- MySQL 5.7+
- 微信开发者工具
- Maven 3.6+（或使用 IDE 内置）

## 快速开始

### 1. 数据库初始化
```bash
mysql -u root -p < LibOrder-java/src/main/resources/liborder.sql
```

### 2. 启动后端
修改 `LibOrder-java/src/main/resources/application.yml` 中的数据库连接和微信配置，然后：
```bash
cd LibOrder-java
mvn spring-boot:run
```
后端默认运行在 `http://127.0.0.1:8080`。

### 3. 启动小程序
1. 用微信开发者工具打开 `LibOrder/` 目录
2. 确认 `LibOrder/miniprogram/setting/setting.js` 中 `API_BASE_URL` 指向后端地址
3. 在开发者工具「详情 → 本地设置」中勾选「不校验合法域名」
4. 编译运行

### 4. 后台登录
在小程序「我的 → 设置」进入后台管理，默认账号密码均为配置文件中设定值（默认 `admin` / `123456`）。
