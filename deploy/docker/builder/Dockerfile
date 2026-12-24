FROM ubuntu:22.04

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        bash \
        ca-certificates \
        curl \
        openssl \
        tar \
        uuid-runtime \
    && rm -rf /var/lib/apt/lists/*

COPY builder/init-chain.sh /usr/local/bin/init-chain.sh
RUN chmod +x /usr/local/bin/init-chain.sh

WORKDIR /data
ENTRYPOINT ["/usr/local/bin/init-chain.sh"]
