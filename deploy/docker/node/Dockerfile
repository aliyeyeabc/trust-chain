FROM ubuntu:22.04

ARG CHAIN_VERSION=v3.17.1
ARG TARGETARCH

RUN apt-get update \
    && apt-get install -y --no-install-recommends ca-certificates curl tar \
    && rm -rf /var/lib/apt/lists/*

RUN set -eux; \
    arch="${TARGETARCH:-}"; \
    if [ -z "${arch}" ]; then \
      case "$(uname -m)" in \
        x86_64) arch="amd64" ;; \
        aarch64) arch="arm64" ;; \
      esac; \
    fi; \
    case "${arch}" in \
      amd64) package="fisco-bcos-linux-x86_64.tar.gz" ;; \
      arm64) package="fisco-bcos-linux-aarch64.tar.gz" ;; \
      *) echo "Unsupported architecture: ${arch}" >&2; exit 1 ;; \
    esac; \
    github="https://github.com/FISCO-BCOS/FISCO-BCOS/releases/download/${CHAIN_VERSION}/${package}"; \
    gitee="https://gitee.com/FISCO-BCOS/FISCO-BCOS/releases/download/${CHAIN_VERSION}/${package}"; \
    curl -fL --retry 3 --retry-delay 2 -o /tmp/fisco-bcos.tar.gz "${github}" \
      || curl -fL --retry 3 --retry-delay 2 -o /tmp/fisco-bcos.tar.gz "${gitee}"; \
    tar -zxf /tmp/fisco-bcos.tar.gz -C /tmp; \
    mv /tmp/fisco-bcos /usr/local/bin/fisco-bcos; \
    chmod +x /usr/local/bin/fisco-bcos; \
    rm -rf /tmp/fisco-bcos.tar.gz /tmp/fisco-bcos*

WORKDIR /data
EXPOSE 30300 20200
ENTRYPOINT ["/usr/local/bin/fisco-bcos"]
CMD ["-c", "config.ini", "-g", "config.genesis"]
