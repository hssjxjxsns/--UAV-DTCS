# low-altitude-digital-twin

**低空飞行器数字孪生协同调度平台** — Low-Altitude Aircraft Digital Twin Collaborative Scheduling Platform

基于 Spring Boot + Vue 3 的低空飞行器管理平台，提供空域管理、飞行器注册审批、任务调度、实时监控与风险预警、AI 智能辅助等功能。
A full-stack low-altitude aircraft management platform built with Spring Boot + Vue 3, providing airspace management, aircraft 
registration and approval, mission scheduling, real-time monitoring and risk warning, AI-powered assistance, and more.

## 系统效果展示

| 用户端首页 | 用户端飞行计划申请 |
|:---:|:---:|
| ![用户端首页](docs/screenshots/用户端首页.png) | ![用户端飞行计划申请](docs/screenshots/用户端飞行计划申请.png) |

| 管理端三维大屏 | 管理端控制台 |
|:---:|:---:|
| ![管理端三维大屏](docs/screenshots/管理端三维大屏.png) | ![管理端控制台](docs/screenshots/管理端控制台.png) |

## 功能特性

- **空域管理** — 可定义管控、限制、禁止及开放空域（支持多边形和圆形区域）
- **飞行器注册与审批** — 飞行器信息登记、飞行员资质管理、审批工作流
- **任务调度** — 飞行任务创建、空域申请、进度追踪
- **实时监控与风险预警** — 管理员 3D 态势感知大屏、自动预警、违规检测
- **起降点管理** — 起降基地的增删改查
- **飞行日志** — 详细的飞行历史记录
- **新闻与政策管理** — 行业新闻和法规政策发布
- **AI 智能助手** — 集成智谱 AI (GLM-4.5-air)，支持智能对话、飞行条件评估、冲突预测、并发容量建议、自动化审批评估
- **用户管理** — 基于角色的权限控制（普通用户 / 管理员）
- **数据统计与导出** — 仪表盘分析、Excel 导出（Apache POI）
- **通知系统** — 任务通知、系统公告、已读/未读追踪

## 技术栈

### 后端

| 技术 | 说明 |
|------|------|
| Java 17 | 运行环境 |
| Spring Boot 3.2.5 | 应用框架 |
| MyBatis 3.0.3 | ORM 持久层 |
| MySQL 8.0+ | 关系型数据库 |
| Spring AI + ZhiPu AI | AI 大模型集成 (GLM-4.5-air) |
| JWT (jjwt 0.12.3) | 身份认证 |
| GeoTools 25.0 + JTS 1.19.0 | 地理空间数据处理 |
| Apache POI 5.2.5 | Excel 导出 |
| PageHelper | 分页插件 |
| Lombok | 代码简化 |
| Spring AOP | 操作日志切面 |

### 前端

| 技术 | 说明 |
|------|------|
| Vue 3.4 | 渐进式前端框架 (Composition API) |
| Vite 4.5 | 构建工具 |
| Pinia 2.1 | 状态管理 |
| Vue Router 4.2 | 路由管理 |
| Element Plus 2.5 | UI 组件库 |
| Axios | HTTP 请求 |
| ECharts 5.5 | 数据可视化 |
| AMap (高德地图) | 地图服务 + 3D 渲染 |
| Three.js 0.162.0 | 3D 图形渲染 |
| Leaflet 1.9.4 | 地图渲染 |
| Turf.js | 地理空间计算 |

## 项目结构

```
CityUAV-DTCS/
├── src/
│   └── main/
│       ├── java/com/csu/cityuavdtcs/
│       │   ├── annotation/       # 自定义注解
│       │   ├── aspect/           # AOP 切面
│       │   ├── common/           # 通用响应类型
│       │   ├── config/           # Spring 配置类
│       │   ├── controller/       # REST 控制器 (22+)
│       │   ├── dto/              # 数据传输对象
│       │   ├── entity/           # 数据库实体类
│       │   ├── exception/        # 全局异常处理
│       │   ├── interceptor/      # 认证拦截器
│       │   ├── mapper/           # MyBatis Mapper 接口
│       │   ├── service/          # 服务接口
│       │   ├── service/impl/     # 服务实现
│       │   ├── task/             # 定时任务
│       │   └── utils/            # 工具类
│       └── resources/
│           ├── application.yml       # 主配置
│           ├── application-dev.yml   # 开发环境配置（需自行创建）
│           ├── application-prod.yml  # 生产环境配置
│           └── mapper/               # MyBatis XML 映射文件
├── frontend/
│   ├── src/
│   │   ├── api/                  # API 接口定义
│   │   ├── components/           # 公共组件
│   │   ├── layout/               # 布局组件
│   │   ├── router/               # 路由配置
│   │   ├── stores/               # Pinia 状态管理
│   │   ├── utils/                # 工具函数
│   │   └── views/                # 页面视图 (27+)
│   ├── .env.example              # 环境变量模板
│   ├── package.json
│   └── vite.config.js
├── docs/
│   └── screenshots/              # 系统效果图
├── pom.xml                       # Maven 配置
├── LICENSE
└── README.md
```

## 环境要求

- **JDK 17** 或更高版本
- **Maven 3.6+**
- **MySQL 8.0+**
- **Node.js 18+** 和 **npm 9+**

## 快速开始

### 1. 克隆项目

```bash
git clone https://github.com/<your-username>/CityUAV-DTCS.git
cd CityUAV-DTCS
```

### 2. 数据库准备

创建 MySQL 数据库：

```sql
CREATE DATABASE cityuav_dtcs DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

数据库表结构会在应用启动时通过 `SchemaAutoUpdater` 自动创建和更新。

### 3. 后端配置

在 `src/main/resources/` 下创建 `application-dev.yml`，填入你的数据库连接信息：

```yaml
spring:
  datasource:
    username: root
    password: your_password

logging:
  level:
    com.csu.cityuavdtcs: debug
    org.springframework.web: debug
```

同时需要在 `application.yml` 中替换以下配置项（搜索 `************************` 占位符）：

| 配置项 | 说明 | 获取方式 |
|--------|------|----------|
| `spring.ai.zhipuai.api-key` | 智谱 AI API Key | [智谱开放平台](https://open.bigmodel.cn/) 注册后获取 |
| `amap.key` | 高德地图 Web 服务 Key | [高德开放平台](https://console.amap.com/) 创建应用，获取 Web 服务类型的 Key |
| `dem.file-path` | DEM 高程数据文件路径 | 下载 SRTM 高程数据（如 `srtm_59_08.img`），填入本地路径 |
| `app.geojson.building-path` | 建筑 GeoJSON 数据路径 | 准备 WGS84 (EPSG:4326) 坐标系的建筑 GeoJSON 文件，填入路径 |

在 `application.properties` 中替换：

| 配置项 | 说明 |
|--------|------|
| `jwt.secret` | JWT 签名密钥，建议 32 位以上随机字符串 |

### 4. 启动后端

```bash
mvn spring-boot:run
```

后端服务默认运行在 `http://localhost:8000`。

### 5. 前端配置

```bash
cd frontend
cp .env.example .env
```

编辑 `.env` 文件，替换以下占位符：

| 变量 | 说明 | 获取方式 |
|------|------|----------|
| `VITE_AMAP_KEY` | 高德地图 JS API Key | [高德开放平台](https://console.amap.com/) 创建应用，获取 Web端(JS API)类型的 Key |
| `VITE_AMAP_SECURITY_CODE` | 高德地图安全密钥 | 在高德控制台应用中设置安全密钥 |
| `VITE_CESIUM_ION_TOKEN` | Cesium Ion Token | [Cesium Ion](https://ion.cesium.com/tokens) 注册后获取 |

### 6. 建筑数据准备

项目需要一个建筑 GeoJSON 文件用于 3D 渲染。将 `frontend/public/11.txt` 中说明的建筑数据替换为实际的 GeoJSON 文件（WGS84 / EPSG:4326 坐标系），文件名保持 `11.geojson`，并同步更新 `application.yml` 中的 `app.geojson.building-path` 路径。

### 7. 启动前端

```bash
npm install
npm run dev
```

前端开发服务器默认运行在 `http://localhost:3000`。

## 配置文件说明

| 配置文件 | 用途 | 是否提交到 Git |
|----------|------|:---:|
| `application.yml` | 主配置：MySQL、AI、地图、DEM 等（敏感值已替换为 `************************`） | 是 |
| `application-dev.yml` | 开发环境：数据库密码、调试日志 | 否（需自行创建） |
| `application-prod.yml` | 生产环境：独立数据库用户、精简日志 | 是 |
| `application.properties` | 服务端口、JWT、文件上传、CORS | 是 |
| `frontend/.env` | 前端环境变量：高德 Key、Cesium Token | 否（需从 `.env.example` 复制创建） |
| `frontend/.env.example` | 前端环境变量模板 | 是 |

## License

[MIT](LICENSE)
