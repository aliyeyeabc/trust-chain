#!/usr/bin/env bash
# Generate a 4-node FISCO BCOS Air chain and rewrite configs for Docker bridge networking.
set -euo pipefail

CHAIN_VERSION="${CHAIN_VERSION:-v3.17.1}"
NODE_COUNT="${NODE_COUNT:-4}"
DATA_DIR="${DATA_DIR:-/data}"
CHAIN_IP="${CHAIN_IP:-127.0.0.1}"
PACKAGE_DIR="${PACKAGE_DIR:-/opt/packages}"

# Static addresses must match docker-compose.yml.
NODE_IPS=(
  "${NODE0_IP:-172.28.0.11}"
  "${NODE1_IP:-172.28.0.12}"
  "${NODE2_IP:-172.28.0.13}"
  "${NODE3_IP:-172.28.0.14}"
)

if [[ "${NODE_COUNT}" -ne 4 ]]; then
  echo "Docker deployment currently supports NODE_COUNT=4."
  exit 1
fi

mkdir -p "${DATA_DIR}"
cd "${DATA_DIR}"

if [[ -f .initialized && -d nodes/node0 && -d sdk ]]; then
  echo "Chain files already exist in ${DATA_DIR}. Skip generation."
  exit 0
fi

detect_package_name() {
  case "$(uname -m)" in
    x86_64) echo "fisco-bcos-linux-x86_64.tar.gz" ;;
    aarch64|arm64) echo "fisco-bcos-linux-aarch64.tar.gz" ;;
    *)
      echo "Unsupported architecture: $(uname -m)" >&2
      exit 1
      ;;
  esac
}

if [[ ! -f build_chain.sh ]]; then
  if [[ -f "${PACKAGE_DIR}/build_chain.sh" ]]; then
    echo "Using local build_chain.sh from ${PACKAGE_DIR}"
    cp "${PACKAGE_DIR}/build_chain.sh" build_chain.sh
  else
    echo "Local build_chain.sh not found: ${PACKAGE_DIR}/build_chain.sh"
    echo "Download https://github.com/FISCO-BCOS/FISCO-BCOS/releases/download/${CHAIN_VERSION}/build_chain.sh"
    echo "and place it in deploy/docker before starting the chain."
    exit 1
  fi
  chmod u+x build_chain.sh
fi

package_name="$(detect_package_name)"
if [[ ! -f "${PACKAGE_DIR}/${package_name}" ]]; then
  echo "Local package not found: ${PACKAGE_DIR}/${package_name}"
  echo "Download it and place it in deploy/docker before starting the chain."
  exit 1
fi

echo "Using local package: ${PACKAGE_DIR}/${package_name}"
rm -rf /tmp/fisco-bcos-pkg
mkdir -p /tmp/fisco-bcos-pkg
tar -zxf "${PACKAGE_DIR}/${package_name}" -C /tmp/fisco-bcos-pkg
if [[ ! -f /tmp/fisco-bcos-pkg/fisco-bcos ]]; then
  echo "Local package does not contain fisco-bcos: ${PACKAGE_DIR}/${package_name}"
  exit 1
fi
chmod +x /tmp/fisco-bcos-pkg/fisco-bcos
binary_args=(-e /tmp/fisco-bcos-pkg/fisco-bcos)

echo "Generating ${NODE_COUNT}-node chain files ..."
bash build_chain.sh \
  -v "${CHAIN_VERSION}" \
  -l "${CHAIN_IP}:${NODE_COUNT}" \
  -p "30300,20200" \
  -o generated \
  "${binary_args[@]}"

SRC_DIR="${DATA_DIR}/generated/${CHAIN_IP}"
if [[ ! -d "${SRC_DIR}/node0" || ! -d "${SRC_DIR}/sdk" ]]; then
  echo "Chain generation failed: ${SRC_DIR}"
  exit 1
fi

peers=""
for i in $(seq 0 $((NODE_COUNT - 1))); do
  if [[ -n "${peers}" ]]; then
    peers="${peers},"
  fi
  peers="${peers}\"${NODE_IPS[$i]}:30300\""
done
nodes_json="{\"nodes\":[${peers}]}"

rm -rf "${DATA_DIR}/nodes" "${DATA_DIR}/sdk"
mkdir -p "${DATA_DIR}/nodes"
cp -a "${SRC_DIR}/sdk" "${DATA_DIR}/sdk"

for i in $(seq 0 $((NODE_COUNT - 1))); do
  src="${SRC_DIR}/node${i}"
  dest="${DATA_DIR}/nodes/node${i}"
  mkdir -p "${dest}"
  cp -a "${src}/." "${dest}/"

  # Each container listens on the same internal ports; host ports are mapped by Compose.
  sed -i "s/listen_port=$((30300 + i))/listen_port=30300/" "${dest}/config.ini"
  sed -i "s/listen_port=$((20200 + i))/listen_port=20200/" "${dest}/config.ini"
  printf '%s\n' "${nodes_json}" > "${dest}/nodes.json"
done

touch "${DATA_DIR}/.initialized"
echo "Chain files ready in ${DATA_DIR}"
echo "SDK certificates: ${DATA_DIR}/sdk"
