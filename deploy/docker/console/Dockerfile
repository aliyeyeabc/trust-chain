FROM eclipse-temurin:17-jre-jammy

ARG CONSOLE_VERSION=v3.7.0

RUN apt-get update \
    && apt-get install -y --no-install-recommends bash bzip2 ca-certificates curl tar \
    && rm -rf /var/lib/apt/lists/*

COPY . /opt/fisco-packages

WORKDIR /opt
RUN set -eux; \
    if [ ! -f /opt/fisco-packages/console.tar.gz ]; then \
      echo "Local package not found: console.tar.gz" >&2; \
      echo "Place it in deploy/docker before building the console image." >&2; \
      exit 1; \
    fi; \
    echo "Using local package: console.tar.gz"; \
    cp /opt/fisco-packages/console.tar.gz /tmp/console.tar.gz; \
    tar -zxf /tmp/console.tar.gz -C /opt; \
    chmod +x /opt/console/*.sh; \
    rm -rf /tmp/console.tar.gz /opt/fisco-packages

COPY console/entrypoint.sh /usr/local/bin/console-entrypoint.sh
COPY console/compile-contract.sh /usr/local/bin/compile-contract.sh
RUN chmod +x /usr/local/bin/console-entrypoint.sh /usr/local/bin/compile-contract.sh

# Console native libraries use OpenSSL 1.1. Jammy's OpenSSL 3 config makes
# them look for libproviders.so unless OPENSSL_CONF is overridden.
ENV OPENSSL_CONF=/dev/null

WORKDIR /opt/console
ENTRYPOINT ["/usr/local/bin/console-entrypoint.sh"]
CMD ["sleep", "infinity"]
