---
name: hkbdst-start
description: 启动 HKBDST2026 项目的前后端服务。当用户说启动项目、启动前后端、run project 时使用。适用于 macos 环境下本地开发。
---

# HKBDST2026 启动流程

## 项目路径

```
前端: /Users/wangwei/IdeaProjects/HKBDST2026/deploy/web
后端: /Users/wangwei/IdeaProjects/HKBDST2026/deploy/service
```

## 端口

| 服务 | 端口 | 健康检查 |
|------|------|----------|
| Spring Boot 后端 | 19385 | `GET /sunsheen_system/service/CheckLogin` |
| Vite 前端 | 3006 | `GET /sunsheen_system/` |

## 启动步骤

### 1. 检查端口是否被占用

```bash
lsof -i :19385 -sTCP:LISTEN -t 2>/dev/null
lsof -i :3006 -sTCP:LISTEN -t 2>/dev/null
```

如果有输出说明端口被占用，先 kill 对应 PID。

### 2. 并行启动前后端（后台运行）

```bash
# 后端
cd /Users/wangwei/IdeaProjects/HKBDST2026/deploy/service && mvn spring-boot:run -Dspring-boot.run.profiles=dev

# 前端
cd /Users/wangwei/IdeaProjects/HKBDST2026/deploy/web && pnpm dev
```

两个命令都加 `run_in_background: true`，timeout 分别设 600000 和 300000。

### 3. 等待 + 验证

启动后等待约 **55 秒**（后端 Maven 编译 + Spring Boot 启动需要时间），然后用 curl 验证：

```bash
curl -s -o /dev/null -w "后端 HTTP %{http_code}\n" http://127.0.0.1:19385/sunsheen_system/service/CheckLogin
curl -s -o /dev/null -w "前端 HTTP %{http_code}\n" http://127.0.0.1:3006/sunsheen_system/
```

两个都返回 **HTTP 200** 就算启动成功。

### 4. 报告结果

输出简洁表格：

```
✅ 启动完成

- 后端：http://localhost:19385/sunsheen_system/service/
- 前端：http://localhost:3006/sunsheen_system/
```

## 已知坑

### Maven 本地仓库路径

自定义路径：`/Users/wangwei/Downloads/Java开发环境/apache-maven-3.9.11/store/`

不是默认的 `~/.m2/repository/`。hearken 自研 jar 必须放在这个路径下。

### hearken 自研依赖

Maven 中央仓库没有这些包，从公司 Maven 私服手动下载到本地仓库：

```
http://maven.hearker.com/repository/maven-releases/com/sunsheen/{artifact}/1.0.0/{artifact}-1.0.0.jar
```

需要的包：`hearken-service`、`hearken-core`、`hearken-dao`、`hearken-dao-jform`、`hearken-neo4j`、`hearken-service-bflow`

### CAS vs Sa-Token 登录模式

前端 `.env` 中 `VITE_LOGIN_MODE`：
- `authSaTokenStrategy` — 本地登录（默认用这个）
- `authCasStrategy` — 跳 CAS 域名，本地开发没用

改 `.env` 后 Vite 会自动重启，无需手动 kill。

### 代理端口

`vite.config.ts` 中 `/sunsheen_system/service/` 代理目标必须是 `http://127.0.0.1:19385/sunsheen_system/service/`，不是 19384。

### 达梦数据库连接无效

后端启动日志出现 `dm数据库连接池配置无效` 可以忽略，不影响启动。但实际业务接口需要正确的数据库连接才能工作。
