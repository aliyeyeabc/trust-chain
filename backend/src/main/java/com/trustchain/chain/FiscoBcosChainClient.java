package com.trustchain.chain;

import com.trustchain.common.BusinessException;
import com.trustchain.config.TrustChainProperties;
import org.fisco.bcos.sdk.v3.BcosSDK;
import org.fisco.bcos.sdk.v3.client.Client;
import org.fisco.bcos.sdk.v3.crypto.keypair.CryptoKeyPair;
import org.fisco.bcos.sdk.v3.model.TransactionReceipt;
import org.fisco.bcos.sdk.v3.transaction.manager.AssembleTransactionProcessor;
import org.fisco.bcos.sdk.v3.transaction.manager.TransactionProcessorFactory;
import org.fisco.bcos.sdk.v3.transaction.model.dto.CallResponse;
import org.fisco.bcos.sdk.v3.transaction.model.dto.TransactionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class FiscoBcosChainClient implements ChainClient {

    private static final Logger log = LoggerFactory.getLogger(FiscoBcosChainClient.class);

    private final TrustChainProperties properties;
    private final ResourceLoader resourceLoader;

    private BcosSDK sdk;
    private Client client;
    private AssembleTransactionProcessor processor;
    private String abi;
    private String bin;
    private String contractAddress;
    private boolean ready;

    public FiscoBcosChainClient(TrustChainProperties properties, ResourceLoader resourceLoader) {
        this.properties = properties;
        this.resourceLoader = resourceLoader;
    }

    public synchronized void start() {
        try {
            Path configFile = Path.of(properties.getChain().getConfigFile()).toAbsolutePath().normalize();
            if (!Files.exists(configFile)) {
                log.warn("Chain config file not found: {}", configFile);
                return;
            }
            abi = readResource(properties.getChain().getAbiPath());
            bin = readOptionalResource(properties.getChain().getBinPath());
            sdk = BcosSDK.build(configFile.toString());
            client = sdk.getClient(properties.getChain().getGroup());
            CryptoKeyPair keyPair = client.getCryptoSuite().getCryptoKeyPair();
            processor = TransactionProcessorFactory.createAssembleTransactionProcessor(client, keyPair, "", "");
            contractAddress = resolveContractAddress();
            ready = contractAddress != null && !contractAddress.isBlank();
            if (ready) {
                log.info("FISCO BCOS chain client ready, contract={}", contractAddress);
            } else {
                log.warn("Chain connected but contract address is empty");
            }
        } catch (Exception ex) {
            ready = false;
            log.warn("Failed to initialize FISCO BCOS client: {}", ex.getMessage());
        }
    }

    @Override
    public boolean available() {
        return ready;
    }

    @Override
    public ChainTxResult issue(
            String evidenceNo,
            String fileHash,
            String issuerId,
            long issuedAt,
            long version,
            String signature,
            String previousNo
    ) {
        ensureReady();
        List<Object> params = List.of(
                evidenceNo,
                fileHash,
                issuerId,
                BigInteger.valueOf(issuedAt),
                BigInteger.valueOf(version),
                signature,
                previousNo == null ? "" : previousNo
        );
        return send("issue", params);
    }

    @Override
    public ChainTxResult revoke(String evidenceNo, String reason) {
        ensureReady();
        return send("revoke", List.of(evidenceNo, reason == null ? "" : reason));
    }

    @Override
    public ChainEvidence getByNo(String evidenceNo) {
        ensureReady();
        CallResponse response = call("getByNo", List.of(evidenceNo));
        List<?> values = response.getReturnObject();
        ChainEvidence evidence = new ChainEvidence();
        if (values == null || values.size() < 11) {
            evidence.setExists(false);
            return evidence;
        }
        evidence.setEvidenceNo(asString(values.get(0)));
        evidence.setFileHash(asString(values.get(1)));
        evidence.setIssuerId(asString(values.get(2)));
        evidence.setIssuedAt(asLong(values.get(3)));
        evidence.setVersion(asLong(values.get(4)));
        evidence.setSignature(asString(values.get(5)));
        evidence.setStatus((int) asLong(values.get(6)));
        evidence.setSupersededBy(asString(values.get(7)));
        evidence.setPreviousNo(asString(values.get(8)));
        evidence.setRevokeReason(asString(values.get(9)));
        evidence.setExists(asBoolean(values.get(10)));
        return evidence;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<String> getNosByHash(String fileHash) {
        ensureReady();
        CallResponse response = call("getNosByHash", List.of(fileHash));
        List<?> values = response.getReturnObject();
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        Object first = values.get(0);
        if (first instanceof List<?> list) {
            List<String> result = new ArrayList<>();
            for (Object item : list) {
                result.add(asString(item));
            }
            return result;
        }
        return List.of();
    }

    private ChainTxResult send(String function, List<Object> params) {
        try {
            TransactionResponse response = processor.sendTransactionAndGetResponse(contractAddress, abi, function, params);
            TransactionReceipt receipt = response.getTransactionReceipt();
            boolean success = response.getReturnCode() == 0 && receipt != null && receipt.isStatusOK();
            Long blockNumber = null;
            if (receipt != null && receipt.getBlockNumber() != null) {
                blockNumber = receipt.getBlockNumber().longValue();
            }
            String message = success ? "ok" : firstNonBlank(response.getReturnMessage(), receipt == null ? null : receipt.getMessage(), "链上交易失败");
            return new ChainTxResult(
                    success,
                    receipt == null ? null : receipt.getTransactionHash(),
                    blockNumber,
                    contractAddress,
                    message
            );
        } catch (Exception ex) {
            return new ChainTxResult(false, null, null, contractAddress, ex.getMessage());
        }
    }

    private CallResponse call(String function, List<Object> params) {
        try {
            CallResponse response = processor.sendCall("", contractAddress, abi, function, params);
            if (response.getReturnCode() != 0) {
                throw new BusinessException("查询链上存证失败: " + response.getReturnMessage());
            }
            return response;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("查询链上存证失败");
        }
    }

    private String resolveContractAddress() throws Exception {
        String configured = properties.getChain().getContractAddress();
        if (configured != null && !configured.isBlank()) {
            return configured.trim();
        }
        Path stored = Path.of("data/chain/contract-address.txt");
        if (Files.exists(stored)) {
            String saved = Files.readString(stored).trim();
            if (!saved.isBlank()) {
                return saved;
            }
        }
        if (bin == null || bin.isBlank()) {
            return "";
        }
        TransactionResponse response = processor.deployAndGetResponse(abi, bin, List.of());
        if (response.getReturnCode() != 0 || response.getContractAddress() == null) {
            throw new BusinessException("部署存证合约失败: " + response.getReturnMessage());
        }
        Files.createDirectories(stored.getParent());
        Files.writeString(stored, response.getContractAddress());
        return response.getContractAddress();
    }

    private void ensureReady() {
        if (!ready) {
            throw new BusinessException(503, "链节点尚未就绪，请检查节点、证书和合约地址配置");
        }
    }

    private String readResource(String location) throws Exception {
        String content = readOptionalResource(location);
        if (content == null || content.isBlank()) {
            throw new IllegalStateException("缺少合约 ABI: " + location);
        }
        return content;
    }

    private String readOptionalResource(String location) throws Exception {
        if (location == null || location.isBlank()) {
            return null;
        }
        if (location.startsWith("classpath:")) {
            Resource resource = resourceLoader.getResource(location);
            if (!resource.exists()) {
                return null;
            }
            try (var in = resource.getInputStream()) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
            }
        }
        Path path = Path.of(location);
        if (!Files.exists(path)) {
            return null;
        }
        return Files.readString(path).trim();
    }

    private String asString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private long asLong(Object value) {
        if (value instanceof BigInteger bigInteger) {
            return bigInteger.longValue();
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null || String.valueOf(value).isBlank()) {
            return 0L;
        }
        return Long.parseLong(String.valueOf(value));
    }

    private boolean asBoolean(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "链上交易失败";
    }
}
