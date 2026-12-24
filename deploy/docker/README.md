# FISCO BCOS 3.x Docker 部署

在已安装 Docker 和 Docker Compose 的 Linux 服务器上执行。节点镜像使用官方 `v3.17.1` 预编译二进制构建，因为官方 Docker Hub 目前没有对应的 `v3.17.1` 标签。控制台镜像包含 Java 17 和 FISCO BCOS 控制台。

宿主机需要：

- Docker
- Docker Compose
- 能访问 GitHub 或 Gitee，用于构建镜像和生成链证书

## 启动

```bash
cd deploy/docker
bash up.sh
```

`up.sh` 会：

1. 构建节点、建链和控制台镜像
2. 生成 4 个节点的证书和配置
3. 启动 4 个节点容器和控制台容器
4. 在控制台容器中编译 `FileEvidence.sol`

默认端口：

- P2P：`30300-30303`
- RPC：`20200-20203`

可用环境变量或 `.env` 覆盖 `CHAIN_VERSION`、`CONSOLE_VERSION`。

也可以直接使用 Compose：

```bash
cd deploy/docker
docker compose up -d --build
```

## 控制台

```bash
bash console.sh
# deploy FileEvidence
```

后端如果已经拿到 ABI 和 BIN，也可以在启动时自行部署合约，不必进入控制台。

## 停止

```bash
bash down.sh
```

链数据和证书保存在 `deploy/docker/data/`。删除该目录会丢掉当前链。

## 后端需要的链信息

- 节点地址：`127.0.0.1:20200`，或服务器实际 IP 加 RPC 端口
- SDK 证书：`deploy/docker/data/sdk` 中的 `ca.crt`、`sdk.crt`、`sdk.key`
- 合约地址：控制台部署结果，或后端自动部署后写入的地址
- 编译产物：`backend/src/main/resources/abi/FileEvidence.abi`、`backend/src/main/resources/bin/FileEvidence.bin`

把 SDK 证书复制到后端 `data/chain/conf`，并按 `config.toml.example` 准备 `data/chain/config.toml`。
