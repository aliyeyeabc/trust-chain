package com.trustchain.chain;

public class ChainTxResult {

    private final boolean success;
    private final String txHash;
    private final Long blockNumber;
    private final String contractAddress;
    private final String message;

    public ChainTxResult(boolean success, String txHash, Long blockNumber, String contractAddress, String message) {
        this.success = success;
        this.txHash = txHash;
        this.blockNumber = blockNumber;
        this.contractAddress = contractAddress;
        this.message = message;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getTxHash() {
        return txHash;
    }

    public Long getBlockNumber() {
        return blockNumber;
    }

    public String getContractAddress() {
        return contractAddress;
    }

    public String getMessage() {
        return message;
    }
}
