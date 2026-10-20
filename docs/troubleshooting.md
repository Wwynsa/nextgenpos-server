# 踩坑记录

## 2026-10-20：Knife4j 调用业务接口返回“系统异常: null”

### 现象

- 服务启动成功，Tomcat 监听 8080。
- `/doc.html` 与 `/v3/api-docs` 均能正常打开。
- 在 Knife4j 中调用 Category、Product 的任意接口，响应体都是：

  ```json
  {
    "code": 500,
    "message": "系统异常: null",
    "data": null
  }
  ```

### 排查结论

起初怀疑多模块拆分后 Mapper 没有被扫描，或 Mapper XML 没有打进 `mis-pos` 的 jar。实际排查后可以排除这个原因：

1. 启动类位于 `cn.edu.scau.mis`，`@SpringBootApplication` 默认从这个包向下扫描 Controller、Service 等组件。
2. 启动类上的 `@MapperScan("cn.edu.scau.mis.mapper")` 能扫描依赖 jar 中同包下的 Mapper 接口，不要求 Mapper 与启动类位于同一个 Maven 模块。
3. 生产配置使用 `classpath*:mapper/**/*.xml`。`classpath*:` 会检查所有 classpath 根，包括依赖模块打包出的 jar；`**` 允许 XML 位于子目录。
4. `mis-pos/src/main/resources/mapper/` 下的 XML 已由 Maven 复制到 `target/classes/mapper/`，并打入 `mis-pos-1.0.0.jar`。
5. 真实堆栈中已经出现
   `mis-pos-1.0.0.jar!/mapper/CategoryMapper.xml`，说明 Mapper XML 确实被加载；同时能看到 MyBatis Mapper 代理执行到 `SqlSessionTemplate.selectList`，说明 Service 中的 Mapper 也不是 `null`。

真实异常链是：

```text
MyBatisSystemException: null
  -> CannotGetJdbcConnectionException
  -> CommunicationsException
  -> java.net.ConnectException: Connection refused
```

根因是本机 `MySQL80` Windows 服务当时处于 `Stopped` 状态，应用无法连接 `localhost:3306/nextgenpos`。`MyBatisSystemException` 的外层 message 为 `null`，全局异常处理器最终只输出了“系统异常: null”，把真正原因遮住了。

### 最小修复

无需修改 Mapper 扫描、Mapper XML 路径或表结构，只需启动本机 MySQL 服务：

```powershell
# 在管理员 PowerShell 中执行
Start-Service MySQL80
```

也可以用：

```powershell
net start MySQL80
```

随后确认 3306 已监听：

```powershell
Get-NetTCPConnection -State Listen -LocalPort 3306
```

### 回归结果

MySQL 恢复后，Category 与 Product 的新增、详情、条件/分页列表、修改、删除接口全部通过，`/doc.html` 与 `/v3/api-docs` 返回正常。

### 避免再次误判

- 启动应用前先检查数据库服务与 3306 端口。
- 遇到 `MyBatisSystemException: null` 时，不能只看全局异常响应的 message，必须查看服务端完整异常链。
- `Connection refused` 属于网络/数据库进程问题；如果 Mapper 未注入，通常是 Spring 创建 Bean 失败，应用往往无法正常启动。
- 若未来确认 XML 缺失，再检查模块是否依赖了 `mybatis-spring-boot-starter`、资源是否进入 `target/classes`，以及配置是否使用 `classpath*:`。

## 2026-10-20：Product 迁移 MyBatis-Plus

### 依赖与配置

- Spring Boot 3 项目使用 `mybatis-plus-spring-boot3-starter:3.5.7`，不能误用只面向 Spring Boot 2 的 `mybatis-plus-boot-starter`。
- 原有 `mybatis-spring-boot-starter` 已由 MyBatis-Plus Starter 取代，避免两套 MyBatis 自动配置和依赖版本叠加。
- 配置前缀从 `mybatis` 改为 `mybatis-plus`。原 `mybatis.mapper-locations` 不会被 MyBatis-Plus Starter 读取。
- Category 继续使用原生 Mapper 和 XML；`classpath*:mapper/**/*.xml` 仍负责加载其 XML，因此两套写法可以在同一项目中并存。

### 分页容易漏掉的配置

只调用 `BaseMapper.selectPage` 并不会自动生成分页 SQL，还需要注册：

```java
MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
```

没有 `PaginationInnerInterceptor` 时，常见结果是分页对象有值，但 SQL 没有执行真正的 `LIMIT`。本次通过测试日志确认实际 SQL 包含 `LIMIT ?,?`。

### 删除 ProductMapper.xml 后要 clean

直接执行 `mvn test` 时，旧的 `ProductMapper.xml` 可能仍留在 `target/classes`，MyBatis-Plus 会警告：

```text
ProductMapper.insert Has been loaded by XML ...
```

原因是 Maven 的增量构建不会主动删除已经从源码中移除的资源。执行一次 `mvn clean test` 后，旧 XML 才会从产物中消失。提交和验收前应使用 clean 构建，避免陈旧 XML 与 `BaseMapper` 注入的方法冲突。

### 课程对比点

- Category：原生 MyBatis `Mapper + XML`，SQL 明确、可控，适合展示 MyBatis 基础。
- Product：`BaseMapper + Page + LambdaQueryWrapper`，单表 CRUD 与动态条件代码更少，`Product::getXxx` 可借助编译期方法引用减少字段名拼写错误。
- Product 没有继承 ActiveRecord 的 `Model`，持久化入口仍统一放在 Mapper/Service 中。

## 2026-10-20：MinIO 接入

### 独立基础设施模块需要 Spring 依赖

`mis-oss` 原本是空模块。加入 `@Component`、`@ConfigurationProperties` 和 Bean 配置后，不能只引入 MinIO SDK，还需要 Spring 容器依赖。这里选择轻量的 `spring-boot-starter`，不引入 Web Starter，避免基础设施模块反向依赖 Controller/HTTP。

### bucket 与对象前缀不要重复

第一版把 bucket 和商品对象前缀都命名为 `products`，最终 URL 变成：

```text
http://localhost:9000/products/products/...
```

后续改为 bucket=`mis-images`、对象前缀=`products/`。bucket 负责资源大类，对象前缀负责业务子目录，URL 更清晰，也便于以后区分头像、商品图等资源。

### 开发环境的公开读权限

`mc anonymous set download` 是为了让开发阶段可以直接预览图片。生产环境应改为私有 bucket，并通过签名 URL、CDN 鉴权或网关控制访问，不能直接沿用公开读策略。

### MinIO SDK 与 S3 协议

MinIO Java SDK 使用 S3 协议。缺少 Docker 时，可以用兼容 S3 的本地测试服务验证上传、URL 访问和删除链路；正式环境仍应按 `docker-compose.yml` 启动 MinIO，确保 bucket、控制台和实际配置一致。
