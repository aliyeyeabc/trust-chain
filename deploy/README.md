# FISCO BCOS 3.x 部署说明

这些脚本在链服务器上执行，不在开发机安装 PostgreSQL 或 FISCO BCOS。

两种部署方式：

| 方式 | 目录 | 适用情况 |
|---|---|---|
| 二进制 | `deploy/bin` | 服务器直接运行官方节点程序和控制台 |
| Docker | `deploy/docker` | 服务器用容器运行节点和控制台 |

后端连接模板见 `deploy/config.toml.example`。

## 后端需要的链信息

- 节点 IP 和 RPC 端口
- SDK 证书目录中的 `ca.crt`、`sdk.crt`、`sdk.key`
- 已部署的 `FileEvidence` 合约地址
- 如已编译，提供 `FileEvidence.bin`

这些信息只写入本地配置，不写入仓库。
