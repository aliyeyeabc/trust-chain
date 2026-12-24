package com.trustchain.chain;

public class ChainEvidence {

    private String evidenceNo;
    private String fileHash;
    private String issuerId;
    private long issuedAt;
    private long version;
    private String signature;
    private int status;
    private String supersededBy;
    private String previousNo;
    private String revokeReason;
    private boolean exists;

    public String statusName() {
        return switch (status) {
            case 1 -> "ACTIVE";
            case 2 -> "REVOKED";
            case 3 -> "SUPERSEDED";
            default -> "NONE";
        };
    }

    public String getEvidenceNo() {
        return evidenceNo;
    }

    public void setEvidenceNo(String evidenceNo) {
        this.evidenceNo = evidenceNo;
    }

    public String getFileHash() {
        return fileHash;
    }

    public void setFileHash(String fileHash) {
        this.fileHash = fileHash;
    }

    public String getIssuerId() {
        return issuerId;
    }

    public void setIssuerId(String issuerId) {
        this.issuerId = issuerId;
    }

    public long getIssuedAt() {
        return issuedAt;
    }

    public void setIssuedAt(long issuedAt) {
        this.issuedAt = issuedAt;
    }

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }

    public String getSignature() {
        return signature;
    }

    public void setSignature(String signature) {
        this.signature = signature;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getSupersededBy() {
        return supersededBy;
    }

    public void setSupersededBy(String supersededBy) {
        this.supersededBy = supersededBy;
    }

    public String getPreviousNo() {
        return previousNo;
    }

    public void setPreviousNo(String previousNo) {
        this.previousNo = previousNo;
    }

    public String getRevokeReason() {
        return revokeReason;
    }

    public void setRevokeReason(String revokeReason) {
        this.revokeReason = revokeReason;
    }

    public boolean isExists() {
        return exists;
    }

    public void setExists(boolean exists) {
        this.exists = exists;
    }
}
