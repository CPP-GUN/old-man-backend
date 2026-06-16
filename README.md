# ai_talk_with_children

一个基于 Spring Boot 3.5 的 AI 交互后端项目，面向老人陪伴、语音交互和多模态内容处理场景，集成了 WebSocket、MyBatis-Flex、LangChain4j、Redis、MySQL、Knife4j 等能力。

## 项目特性

- AI 对话与流式输出
- WebSocket 实时通信
- 语音转文本与文本转语音
- Redis 会话与缓存支持
- MySQL 数据持久化
- Knife4j / OpenAPI 接口文档
- 文件上传与静态资源管理

## 技术栈

- Java 21
- Spring Boot 3.5.6
- Maven
- MyBatis-Flex
- LangChain4j
- Spring WebSocket
- Spring Session + Redis
- MySQL
- Knife4j

## 目录结构

- `src/main/java`：业务代码
- `src/main/resources`：配置文件、Mapper、静态资源
- `src/test/java`：测试代码
- `static`：本地静态资源目录

## 本地运行

1. 准备环境
   - JDK 21
   - Maven 3.9+，或者直接使用仓库自带的 Maven Wrapper
   - MySQL
   - Redis
2. 修改本地配置
   - 复制或编辑 `src/main/resources/application-local.yml`
   - 配置数据库、Redis、AI 接口等必要参数
3. 启动项目

```bash
./mvnw spring-boot:run
```

Windows 可使用：

```bat
mvnw.cmd spring-boot:run
```

也可以先打包再运行：

```bash
./mvnw clean package -DskipTests
java -jar target/ai_talk_with_children-0.0.1-SNAPSHOT.jar
```

## 配置说明

- 默认服务上下文路径为 `/api`
- 接口文档可在启动后通过 Knife4j 页面访问，具体地址以启动日志为准
- 本地敏感配置请放在 `src/main/resources/application-local.yml`，不要提交到仓库

## 注意事项

- 项目依赖外部数据库、Redis 和 AI 服务，启动前请确认相关服务可用
- 如果需要上传到 GitHub，建议先检查本地配置中是否包含密钥、密码或内网地址
