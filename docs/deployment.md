# NextGenPOS v1.0 容器化部署

## 1. 目标拓扑

```text
浏览器
  └── Nginx :80
        ├── Vue 3 静态资源
        ├── /api/* ── Spring Boot :8080
        │                 ├── MySQL :3306
        │                 ├── Redis :6379
        │                 └── MinIO :9000
        └── /storage/* ── MinIO :9000
```

MySQL、Redis 和 MinIO 均挂载命名卷，普通 `docker compose down` 不会删除数据。禁止使用 `docker compose down -v`，否则会删除数据库、缓存和图片卷。

## 2. 云服务器准备

建议 Ubuntu 22.04 或 24.04，至少 2 核 4 GB 内存、40 GB 磁盘。安全组只需要对外开放：

| 端口 | 协议 | 用途 |
| --- | --- | --- |
| 22 | TCP | SSH 管理 |
| 80 | TCP | HTTP 网页和 API 反向代理 |
| 443 | TCP | HTTPS，配置证书后开放 |
| 8080 | TCP | 可选，仅在需要直接访问 Knife4j 时开放 |
| 9001 | TCP | 可选，MinIO 控制台，建议仅对本人 IP 开放 |

不要对公网开放 3306 和 6379。Compose 已将这两个端口绑定为 `127.0.0.1`。

## 3. 安装 Docker

登录 Ubuntu 后执行官方 Docker 软件源安装步骤，然后确认：

```bash
docker --version
docker compose version
```

如果服务器拉取 Docker Hub 较慢，配置可信的镜像加速地址后再执行部署。不要用来历不明的第三方镜像。

## 4. 获取代码

在服务器建立两个并列目录：

```bash
sudo mkdir -p /opt/nextgenpos
sudo chown "$USER":"$USER" /opt/nextgenpos
cd /opt/nextgenpos

git clone https://github.com/Wwynsa/nextgenpos-server.git mis-server
git clone https://github.com/Wwynsa/nextgenpos-vue.git mis-vue
```

Compose 的前端构建上下文是 `../mis-vue`，因此必须保持两个目录并列且目录名分别为 `mis-server`、`mis-vue`。

## 5. 配置环境变量

```bash
cd /opt/nextgenpos/mis-server
cp .env.example .env
nano .env
```

至少修改：

```dotenv
MYSQL_ROOT_PASSWORD=使用强密码
MINIO_ACCESS_KEY=minio管理账号
MINIO_SECRET_KEY=使用强密码
MINIO_PUBLIC_URL=/storage
PUBLIC_BASE_URL=http://你的服务器公网IP或域名
```

支付宝沙箱仍使用 `mock` 时保持：

```dotenv
ALIPAY_MODE=mock
```

若使用真实沙箱，需将 PKCS#8 应用私钥文件安全上传到服务器，例如 `/opt/nextgenpos/keys/alipay-app-private-key.pem`，并将容器内路径写入：

```dotenv
ALIPAY_MODE=real
ALIPAY_APP_ID=你的沙箱APPID
ALIPAY_MERCHANT_PRIVATE_KEY_PATH=/run/secrets/alipay-app-private-key.pem
```

同时在 Compose 的 `backend.volumes` 中只读挂载该文件：

```yaml
volumes:
  - /opt/nextgenpos/keys/alipay-app-private-key.pem:/run/secrets/alipay-app-private-key.pem:ro
```

`.env` 和 `keys` 不得提交 Git。

## 6. 构建并启动

```bash
cd /opt/nextgenpos/mis-server
docker compose up -d --build
docker compose ps
```

第一次启动时 MySQL 自动执行 `sql/schema.sql` 和 `sql/seed_data.sql`。MinIO 初始化容器会创建公开只读的 `mis-images` 存储桶，初始化后显示 `Exited (0)` 属于正常现象。

查看日志：

```bash
docker compose logs -f backend
docker compose logs minio-init
docker compose logs redis
```

## 7. 部署验证

```bash
curl -fsS http://127.0.0.1/healthz
curl -fsS http://127.0.0.1/api/categories
curl -fsS http://127.0.0.1:8080/actuator/health
docker compose exec redis redis-cli ping
```

浏览器访问：

```text
http://服务器公网IP/
```

后端接口文档：

```text
http://服务器公网IP:8080/doc.html
```

完成一笔订单支付后，查询 Redis 中已经生成的缓存：

```bash
docker compose exec redis redis-cli --scan --pattern 'categoryList*'
docker compose exec redis redis-cli --scan --pattern 'dashboard*'
```

系统支付成功后，领域事件监听器会清除仪表盘缓存，避免统计报表长时间显示旧数据。

## 8. 已有数据库升级

如果云服务器复用已有 MySQL 数据，不要重新执行会清空表的 `seed_data.sql`。按日期顺序执行尚未应用的迁移：

```bash
docker compose exec -T mysql mysql -uroot -p nextgenpos \
  < sql/migrations/20261206_multi_payment.sql
```

其余迁移同理逐个执行。迁移前应使用 `mysqldump` 备份。

## 9. HTTPS

绑定域名并完成备案、DNS 解析后，可使用 Certbot 为 Nginx 申请证书。启用 HTTPS 后，将 `.env` 的 `PUBLIC_BASE_URL` 改为 `https://域名`，重新创建 backend 容器：

```bash
docker compose up -d --force-recreate backend
```

## 10. 运维

更新代码：

```bash
cd /opt/nextgenpos/mis-server
git pull --ff-only
docker compose up -d --build
```

备份数据库：

```bash
docker compose exec mysql sh -c \
  'exec mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction nextgenpos' \
  > nextgenpos-$(date +%F).sql
```

备份 MinIO 卷前建议先停止写入，并在维护窗口执行。任何部署变更前都应确认两个 Git 仓库工作区干净。
