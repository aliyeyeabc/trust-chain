# FISCO BCOS 3.x 二进制部署

这些脚本在链服务器上执行，使用官方预编译二进制建链。不在开发机安装 PostgreSQL 或 FISCO BCOS。

## 服务器准备

链服务器需要已有：

- Linux
- `curl`、`openssl`、`bash`
- 部署合约时还需要 Java，供控制台使用

脚本不会自动安装这些软件。

## 建链

```bash
cd deploy/bin
SERVER_IP=<服务器IP> bash deploy-private-chain.sh
SERVER_IP=<服务器IP> bash start-chain.sh
```

默认生成 4 个 Air 节点，版本 `v3.17.1`，P2P 端口从 `30300` 起，RPC 端口从 `20200` 起。

可用环境变量覆盖：

- `CHAIN_VERSION`
- `NODE_COUNT`
- `P2P_START_PORT`
- `RPC_START_PORT`
- `WORK_DIR`

## 控制台与合约

```bash
SERVER_IP=<服务器IP> bash prepare-console.sh
bash compile-contract.sh
```

然后在控制台部署：

```bash
cd fisco/console
OPENSSL_CONF=/dev/null bash start.sh
# deploy FileEvidence
```

`OPENSSL_CONF=/dev/null` 用来避开 Ubuntu 22.04 及以上系统 OpenSSL 3 配置导致的 `libproviders.so` 报错。

把返回的合约地址、节点 RPC 地址，以及 `nodes/<IP>/sdk` 证书交给后端配置。

## 后端需要的链信息

- 节点 IP 和 RPC 端口
- SDK 证书目录中的 `ca.crt`、`sdk.crt`、`sdk.key`
- 已部署的 `FileEvidence` 合约地址
- 如已编译，提供 `FileEvidence.bin`

这些信息只写入本地配置，不写入仓库。
