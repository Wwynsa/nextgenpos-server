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
