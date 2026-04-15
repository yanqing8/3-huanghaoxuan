# 自习室预约系统

一个围绕「多商家自习室预约」场景搭建的完整毕业设计项目，包含：

- 微信小程序用户端
- Spring Boot 后端 API
- Vue 3 Web 管理后台（商家端 + 系统管理端）

当前仓库已经不再是早期的“图书馆综合预约”形态，实际实现聚焦在自习室预约、到店核销、商家经营管理和平台监管。

## 项目概览

### 用户端（微信小程序）

- 基于定位展示附近店铺，支持城市切换与关键词搜索
- 查看店铺详情、自习室详情、营业状态、联系方式
- 按日期、时段、座位发起预约
- 个人中心查看今日预约、预约详情、取消预约
- 预约成功后可查看二维码凭证，并加入手机日历

### 商家端（Web）

- 账号密码登录，首次登录强制修改密码
- 店铺信息维护：名称、封面、简介、地址、经纬度、价格说明、营业状态
- 自习室管理：新增、编辑、上下架
- 座位管理：批量生成座位、启停座位
- 预约管理：筛选预约、核销到店、登记线下支付方式/金额/备注、取消预约
- 工作台查看今日预约、待核销数量等经营数据

### 系统管理端（Web）

- 管理员账号密码登录
- 商家开通、冻结、解冻、重置密码
- 用户查询
- 全平台预约监管与强制取消
- 系统参数配置
- 操作审计日志

## 技术栈

| 层级 | 技术 |
| --- | --- |
| 小程序 | 微信小程序原生开发（WXML / WXSS / JavaScript） |
| Web 管理后台 | Vue 3 + Vite + Pinia + Vue Router + Element Plus + Axios |
| 后端 | Spring Boot 3.2.5 + Java 17 |
| 数据访问 | MyBatis-Plus 3.5.5 |
| 数据库 | MySQL 5.7+ |
| 认证 | JWT（用户端 / Web 端分开处理） |
| 地图能力 | 腾讯地图 SDK + 微信定位能力 |

## 目录结构

```text
.
├── LibOrder/                     # 微信小程序工程
│   ├── miniprogram/              # 小程序主体代码
│   ├── cloudfunctions/           # 历史云函数模板，当前主流程已迁移到 Spring Boot
│   └── project.config.json       # 微信开发者工具项目配置
├── LibOrder-java/                # Spring Boot 后端
│   ├── src/main/java/cn/intgold/liborder/
│   │   ├── web/                  # REST 接口控制器
│   │   ├── service/              # 业务服务
│   │   ├── mapper/               # MyBatis-Plus Mapper
│   │   ├── entity/               # 数据实体
│   │   ├── security/             # JWT 相关
│   │   └── config/               # 应用配置
│   └── src/main/resources/
│       ├── application.yml       # 后端配置
│       └── liborder.sql          # 初始化 SQL
├── admin-vue3/                   # Vue 3 Web 管理后台
└── docs/                         # 需求文档
```

## 当前实现说明

为了兼容早期小程序模板，仓库里还能看到部分 `news`、`meet`、`cloudfunctions` 等遗留代码，但当前实际交付主线是：

1. 用户在小程序查看附近店铺并预约自习室座位
2. 商家在 Web 后台维护店铺、自习室、座位并核销预约
3. 平台管理员在 Web 后台管理商家和全局配置

如果你要继续开发，建议以以下三部分为主：

- `LibOrder/miniprogram/projects/A00/**`
- `LibOrder-java/src/main/java/cn/intgold/liborder/web/**`
- `admin-vue3/src/**`

## 运行环境

- JDK 17+
- Maven 3.6+
- Node.js 18+（建议使用较新的 LTS 版本）
- MySQL 5.7 或 8.x
- 微信开发者工具

## 快速开始

### 1. 初始化数据库

先创建并导入数据库脚本：

```bash
mysql -u root -p < LibOrder-java/src/main/resources/liborder.sql
```

当前 SQL 中包含演示数据，便于本地联调。

### 2. 配置并启动后端

编辑 `LibOrder-java/src/main/resources/application.yml`，至少确认以下配置：

- `spring.datasource.url`
- `spring.datasource.username`
- `spring.datasource.password`
- `app.jwt-secret`
- `app.public-base-url`
- `app.wx.app-id`
- `app.wx.app-secret`
- `app.file-upload-dir`

启动方式：

```bash
cd LibOrder-java
mvn spring-boot:run
```

默认端口：

- 后端 API：`http://127.0.0.1:8080`

说明：

- 项目开启了定时任务，会每 10 分钟自动把超时未到店的预约标记为“已过期”
- 上传文件默认保存到 `uploads/`

### 3. 启动 Web 管理后台

安装依赖并启动：

```bash
cd admin-vue3
npm install
npm run dev
```

默认访问地址：

- Web 后台：`http://127.0.0.1:3000`

联调前请确认：

- `admin-vue3/vite.config.js` 中的代理地址指向你的后端地址
- 如果图片无法显示，可通过环境变量 `VITE_BACKEND_URL` 指定后端静态资源域名

### 4. 启动微信小程序

1. 使用微信开发者工具打开 `LibOrder/`
2. 修改 `LibOrder/miniprogram/setting/setting.js`
3. 将 `API_BASE_URL` 改成你的后端地址
4. 本地开发时关闭域名校验

小程序联调重点配置：

- `API_BASE_URL`：后端地址
- `USE_DEV_LOGIN`：本地没有配置微信 `app-id/app-secret` 时可临时设为 `true`
- `MAP_KEY` / `MAP_SK`：腾讯地图配置

注意：

- `project.config.json` 当前 `urlCheck` 为 `true`，本地调试时通常需要在开发者工具里关闭合法域名校验，或使用私有配置覆盖

## 默认账号

导入示例 SQL 并使用默认配置后，可直接使用管理员账号登录 Web 后台：

- 管理员账号：`admin`
- 管理员密码：`123456`

管理员登录后可以自行创建商家账号。

## 主要接口分组

后端按角色拆成几类接口：

- 用户端 REST：`/api/auth`、`/api/shop`、`/api/study`、`/api/booking`、`/api/user`
- Web 登录：`/api/web`
- 商家端：`/api/merchant`、`/api/merchant/room`、`/api/merchant/booking`
- 系统管理端：`/api/admin/**`
- 小程序兼容调用入口：`/api/cloud/invoke`

其中小程序当前是“兼容适配 + 新 REST 混用”的方式，不是纯云函数架构。

## 数据库表

当前初始化脚本包含 11 张核心表：

- `ax_admin`
- `ax_audit_log`
- `ax_merchant`
- `ax_news`
- `ax_setup`
- `ax_shop`
- `ax_study_booking`
- `ax_study_day`
- `ax_study_room`
- `ax_study_seat`
- `ax_user`

如果后续继续扩展业务，建议优先围绕商家、店铺、自习室、座位、预约这几类表演进。

## 相关文档

- 需求说明：[docs/自习室预约系统-需求规格说明书.md](docs/自习室预约系统-需求规格说明书.md)

## 开发建议

- 先跑通后端和 Web 后台，再联调小程序
- 修改局域网 IP 后，需要同步更新：
  - `LibOrder-java/src/main/resources/application.yml`
  - `LibOrder/miniprogram/setting/setting.js`
  - `admin-vue3/vite.config.js`
- 商家端依赖管理员先开通账号
- 仓库中的账号、密钥、地图配置目前更接近“本地演示值”，正式部署前务必全部替换

## 已知情况

- 仓库目前没有完善的自动化测试脚本，主要依赖手工联调
- `LibOrder/cloudfunctions/` 和部分旧业务代码属于历史遗留，可保留参考，但不是当前主流程
- README 以当前代码实现为准，旧版本中的“图书馆活动/讲座/进馆预约”等描述不再适用于本项目主线
