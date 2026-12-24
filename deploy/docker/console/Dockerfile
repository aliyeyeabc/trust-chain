FROM eclipse-temurin:17-jre-jammy

ARG CONSOLE_VERSION=v3.7.0

RUN apt-get update \
    && apt-get install -y --no-install-recommends bash ca-certificates curl tar \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /opt
RUN set -eux; \
    github="https://github.com/FISCO-BCOS/console/releases/download/${CONSOLE_VERSION}/console.tar.gz"; \
    cos="https://osp-1257653870.cos.ap-guangzhou.myqcloud.com/FISCO-BCOS/console/releases/${CONSOLE_VERSION}/console.tar.gz"; \
    curl -fL --retry 3 --retry-delay 2 -o /tmp/console.tar.gz "${cos}" \
      || curl -fL --retry 3 --retry-delay 2 -o /tmp/console.tar.gz "${github}"; \
    tar -zxf /tmp/console.tar.gz -C /opt; \
    chmod +x /opt/console/*.sh; \
    rm -f /tmp/console.tar.gz

COPY entrypoint.sh /usr/local/bin/console-entrypoint.sh
COPY compile-contract.sh /usr/local/bin/compile-contract.sh
RUN chmod +x /usr/local/bin/console-entrypoint.sh /usr/local/bin/compile-contract.sh

WORKDIR /opt/console
ENTRYPOINT ["/usr/local/bin/console-entrypoint.sh"]
CMD ["sleep", "infinity"]
