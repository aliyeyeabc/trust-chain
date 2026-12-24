package com.trustchain.chain;

import com.trustchain.common.BusinessException;

import java.util.List;

public class DisabledChainClient implements ChainClient {

    @Override
    public boolean available() {
        return false;
    }

    @Override
    public ChainTxResult issue(String evidenceNo, String fileHash, String issuerId, long issuedAt, long version, String signature, String previousNo) {
        throw unavailable();
    }

    @Override
    public ChainTxResult revoke(String evidenceNo, String reason) {
        throw unavailable();
    }

    @Override
    public ChainEvidence getByNo(String evidenceNo) {
        throw unavailable();
    }

    @Override
    public List<String> getNosByHash(String fileHash) {
        throw unavailable();
    }

    private BusinessException unavailable() {
        return new BusinessException(503, "链节点尚未配置或未启用，请先完成 FISCO BCOS 部署并填写本地配置");
    }
}
