# 校园活动报名系统

基于 Spring Boot 4 与 Vue 3 的前后端分离校园活动报名系统，面向**学生、活动发布者、管理员**三类角色，覆盖活动浏览、发布与状态流转、报名与取消、报名名单管理、用户管理等完整业务流程。针对高并发场景实现了接口限流、详情缓存与报名并发控制，并通过 JMeter 对照压测验证优化效果。

本科毕业设计项目。

## 技术栈

| 层次 | 技术 |
| --- | --- |
| 后端 | JDK 17、Spring Boot 4.0.8、MyBatis 4.0.1、JJWT 0.12.6、Lombok |
| 数据库 | MySQL 8（`utf8mb4`） |
| 中间件 | Redis（滑动窗口限流、活动详情缓存）、阿里云 OSS（活动封面图片与附件） |
| 前端 | Vue 3、Vite、Element Plus、Pinia、Vue Router、Axios |
| 测试与文档 | JMeter、Apifox（OpenAPI 3） |

## 功能与权限

| 角色 | 主要能力 |
| --- | --- |
| 学生 student | 浏览活动列表与详情、报名 / 取消报名、我的报名、个人中心 |
| 发布者 publisher | 学生全部能力；发布、编辑、上架 / 下架自己的活动、查看报名名单、按状态筛选 |
| 管理员 admin | 用户管理（修改角色、启用 / 禁用、注销）、查看全部活动；不参与报名 |

后端统一使用 `Result<T>` 响应体与全局异常处理；用户身份、发布者 ID、角色一律由登录态解析，不接受前端传入。

## 目录结构

```
src/main/java/com/px/
├── annotation/     @PublicApi、@RequireRole、@RateLimit
├── common/         Result、UserContext（ThreadLocal）
├── config/         WebMvcConfig、RedisConfig、PasswordEncoderConfig
├── controller/     用户、活动、报名三个控制器
├── dto / vo / entity
├── interceptor/    LoginInterceptor、RateLimitInterceptor
├── mapper/         MyBatis 接口（XML 在 resources/mapper）
├── service/        业务实现、ActivityCacheService
├── exception / handler / utils
src/main/resources/
├── application.yml、lua/sliding_window.lua、mapper/*.xml
frontend/src/        Vue 3 页面、路由、状态管理、API 封装
sql/schema.sql       建表脚本
docs/                接口文档、OpenAPI 描述、测试用例、代码评审材料
perf/                JMeter 脚本与压测令牌生成脚本
```

## 快速开始

**环境要求**：JDK 17、Maven、MySQL 8、Redis、Node.js 18+

1. **初始化数据库**

   ```bash
   mysql -uroot -p < sql/schema.sql
   ```

2. **启动 Redis**（默认端口 6379）

3. **检查配置** `src/main/resources/application.yml`

   数据库与 Redis 密码、JWT 密钥均为本地开发默认值，可按需修改；JWT 密钥支持环境变量 `JWT_SECRET` 覆盖。

   活动封面与附件上传到阿里云 OSS，需提供环境变量 `OSS_ACCESS_KEY_ID`、`OSS_ACCESS_KEY_SECRET`（或用启动参数 `--aliyun.oss.access-key-id=xxx`、`--aliyun.oss.access-key-secret=xxx` 覆盖）。**密钥不写入配置文件**，本仓库已公开。不配密钥时系统仍可正常启动，只是上传封面/附件会提示未配置密钥。bucket 需设置为公共读、私有写。

4. **启动后端**

   ```bash
   mvn spring-boot:run
   ```

   服务运行在 `http://localhost:8080`。

5. **启动前端**

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

   Vite 开发服务器默认 `http://localhost:5173`，已配置 `/api` 代理到后端 8080 端口。

6. **创建账号**：通过注册接口注册的第一个账号为**学生**角色；发布者和管理员角色可由管理员在「用户管理」中修改，或直接修改数据库中 `user.role` 字段（`publisher` / `admin`）。仓库不附带业务数据。

## 关键设计

- **鉴权与权限**：JWT 无状态鉴权 + 拦截器链，自定义 `@RequireRole` 注解做接口级角色控制，拦截器校验失败由全局异常处理器统一输出。
- **接口限流**：Redis ZSET + Lua 脚本实现滑动窗口限流，按用户 / IP 双维度，保证「清理过期—计数—判断—写入」原子性；登录、注册、报名接口分别设置阈值。Redis 不可用时降级放行，避免限流组件自身成为可用性瓶颈。
- **活动详情缓存**：Cache Aside 模式，TTL 1800 秒 + 随机抖动防雪崩，空值占位符防穿透；写操作在事务 `afterCommit` 后删除缓存保证一致性。缓存中不存放与登录用户或当前时间相关的字段。
- **报名并发控制**：`SELECT ... FOR UPDATE` 行锁 + 生成列唯一索引 `uk_activity_user_valid` + 条件更新 + 事务边界，防止超卖与重复报名。单实例部署下未引入分布式锁。
- **封面与附件存储**：图片经后端校验后中转上传至阿里云 OSS，数据库只在 `activity.cover_url` 保存 URL 字符串，不存二进制；前端在列表和详情页有图显图、无图按活动 ID 取色展示渐变色块。活动附件同样中转上传至 OSS，元信息存 `activity_attachment` 表（每活动最多 3 个，单个不超过 10MB，支持 pdf/doc/docx/xls/xlsx/ppt/pptx/zip），保存活动时全量覆盖（旧的逻辑删除、新的重新插入），详情页展示附件列表供下载。
- **开关设计**：`rate-limit.enabled`、`activity-cache.enabled` 可在启动时用参数覆盖，便于做优化前后的对照压测。

## 性能测试

使用 JMeter 完成两组对照压测，脚本位于 `perf/`（`tokens.csv` 未入库，用 `gen_tokens.py` 生成）。

**活动详情接口（200 线程 × 50 循环 = 10000 请求）**

| 指标 | 缓存关闭 | 缓存开启 | 变化 |
| --- | --- | --- | --- |
| 平均响应 | 12 ms | 1 ms | 下降约 92% |
| 99% 分位 | 163 ms | 8 ms | 下降约 95% |
| 最大值 | 662 ms | 15 ms | 下降约 98% |
| 吞吐量 | 6675.6 /sec | 9727.6 /sec | 提升约 46% |

小规模负载（1000 请求）下两轮几乎持平，说明缓存收益与负载强度正相关：低压力下数据库本身不慢，压力越大「削峰」效果越明显。

**报名接口（50 用户 × 10 轮 = 500 请求）**：最终落库恰好 50 条有效报名，零超卖、零重复；限流开启后约一半请求被提前拦截，到达数据库的无效流量显著减少。

## 文档

- `docs/接口文档.md` — 完整接口说明
- `docs/openapi.json` — OpenAPI 3 描述，可导入 Apifox
- `docs/全功能测试用例.md`、`docs/代码评审材料.md`

## 说明

配置文件中的数据库 / Redis 密码为本地开发默认值，仅用于本地运行；部署到真实环境时请通过环境变量或启动参数覆盖，不要沿用默认值。
