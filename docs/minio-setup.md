# MinIO 对象存储本地环境

## 启动

项目根目录提供了 `docker-compose.yml`，其中包含：

- MinIO 服务，API 端口 9000，控制台端口 9001。
- 默认账号和密码均为 `minioadmin`，可通过 `MINIO_ACCESS_KEY`、`MINIO_SECRET_KEY` 同时覆盖服务和初始化容器。
- `minio-init` 初始化容器，自动创建 `mis-images` bucket。
- 开发环境将 bucket 设置为公开只读，浏览器可以直接打开图片 URL。

```powershell
cd D:\idea\program\mis-server
docker compose up -d
```

查看初始化日志：

```powershell
docker compose logs minio-init
```

MinIO 控制台：

```text
http://localhost:9001
```

默认账号：`minioadmin`

默认密码：`minioadmin`

## 应用配置

配置位于 `mis-boot/src/main/resources/application.yml`：

```yaml
oss:
  provider: minio
  upload:
    max-image-size-bytes: 5242880
    product-directory: products
  minio:
    endpoint: http://localhost:9000
    public-url: http://localhost:9000
    access-key: minioadmin
    secret-key: minioadmin
    bucket: mis-images
```

生产环境应通过 `MINIO_ACCESS_KEY`、`MINIO_SECRET_KEY` 等环境变量提供凭据，不应把真实密钥提交到 Git。

## 上传接口

```bash
curl -X POST \
  -F "file=@D:/path/to/product.png;type=image/png" \
  http://localhost:8080/api/oss/images
```

成功响应：

```json
{
  "code": 200,
  "message": "上传成功",
  "data": {
    "objectName": "products/2026/10/20/uuid.png",
    "url": "http://localhost:9000/mis-images/products/2026/10/20/uuid.png"
  }
}
```

删除接口：

```bash
curl -X DELETE \
  "http://localhost:8080/api/oss/images?objectName=products/2026/10/20/uuid.png"
```

## 图片资源管理（可选任务）

`mis-system` 提供集中管理图片资源的接口：

```text
GET    /api/files/images
POST   /api/files/images
DELETE /api/files/images?objectName=...
```

前端“图片资源”页面地址：

```text
http://localhost:5173/files
```

页面支持上传、筛选、预览、复制 URL 和删除图片。商品编辑表单中的“从文件库选择”会调用 `GET /api/files/images`，选中后直接回填主图 URL。

删除图片前页面会二次确认。如果商品仍引用被删除的 URL，商品图片将无法显示。

## 上传校验

- 最大文件大小：5 MB。
- 允许格式：JPG、PNG、GIF、WebP。
- 类型判断读取文件头，不信任客户端传入的 `Content-Type` 或扩展名。
- 对象名由服务端生成，包含业务目录、日期和 UUID，避免原始文件名冲突和路径穿越。

## 扩展阿里云或腾讯云 OSS

`OssService` 是策略接口，当前 `MinioOssService` 的实现标识为 `minio`。

后续接入新云厂商时：

1. 新增 `AliyunOssService` 或 `TencentOssService`，实现 `OssService`。
2. `provider()` 分别返回 `aliyun`、`tencent`。
3. 在配置中切换 `oss.provider`。

`OssServiceFactory` 会从 Spring 容器中按 provider 选择实现，上传控制器和商品业务代码无需修改。不同厂商的 endpoint、bucket、密钥等放在各自的配置属性类中。
