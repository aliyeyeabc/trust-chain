# FISCO BCOS 3.x Docker 部署

在已安装 Docker 和 Docker Compose 的 Linux 服务器上执行。节点镜像使用官方 `v3.17.1` 预编译二进制构建，因为官方 Docker Hub 目前没有对应的 `v3.17.1` 标签。控制台镜像包含 Java 17 和 FISCO BCOS 控制台。

宿主机需要：

- Docker
- Docker Compose
- 能访问 GitHub 或 Gitee，用于构建镜像和生成链证书

如果服务器访问 GitHub 失败，把下面文件放到 `deploy/docker/`：

- ARM64 节点包：`fisco-bcos-linux-aarch64.tar.gz`
- x86_64 节点包：`fisco-bcos-linux-x86_64.tar.gz`
- 建链脚本：`build_chain.sh`
- 控制台包：`console.tar.gz`

`up.sh` 会先检查这些本地文件，构建镜像和生成链证书时优先使用它们。

## 启动

```bash
cd deploy/docker
bash up.sh
```

`up.sh` 会：

1. 构建节点、建链和控制台镜像
2. 生成 4 个节点的证书和配置
3. 启动 4 个节点容器和控制台容器
4. 在控制台容器中编译 `FileEvidence.sol`，生成 ABI 和 BIN。编译时会跳过可选的并行静态分析。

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

如果启动时出现 `[libproviders.so: cannot open shared object file]`，这是 Ubuntu 22.04 及以上系统的 OpenSSL 3 配置和控制台自带 OpenSSL 1.1 不兼容。当前 `console.sh` 会设置 `OPENSSL_CONF=/dev/null` 避开这份系统配置。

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
