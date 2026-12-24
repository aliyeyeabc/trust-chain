// SPDX-License-Identifier: MIT
pragma solidity ^0.8.0;

/**
 * File evidence registry.
 * Stores hashes, issuer identity, signatures and lifecycle status.
 * File content itself is never written on chain.
 */
contract FileEvidence {
    uint8 public constant STATUS_NONE = 0;
    uint8 public constant STATUS_ACTIVE = 1;
    uint8 public constant STATUS_REVOKED = 2;
    uint8 public constant STATUS_SUPERSEDED = 3;

    struct Record {
        string evidenceNo;
        string fileHash;
        string issuerId;
        uint256 issuedAt;
        uint256 version;
        string signature;
        uint8 status;
        string supersededBy;
        string previousNo;
        string revokeReason;
        bool exists;
    }

    mapping(bytes32 => Record) private records;
    mapping(bytes32 => string[]) private hashIndex;

    event Issued(string evidenceNo, string fileHash, string issuerId, uint256 version);
    event Revoked(string evidenceNo, string reason);
    event Superseded(string oldEvidenceNo, string newEvidenceNo);

    function issue(
        string calldata evidenceNo,
        string calldata fileHash,
        string calldata issuerId,
        uint256 issuedAt,
        uint256 version,
        string calldata signature,
        string calldata previousNo
    ) external {
        require(bytes(evidenceNo).length > 0, "empty evidenceNo");
        require(bytes(fileHash).length > 0, "empty fileHash");
        require(bytes(issuerId).length > 0, "empty issuerId");
        require(bytes(signature).length > 0, "empty signature");
        require(version > 0, "invalid version");

        bytes32 key = keccak256(bytes(evidenceNo));
        require(!records[key].exists, "evidence exists");

        records[key] = Record({
            evidenceNo: evidenceNo,
            fileHash: fileHash,
            issuerId: issuerId,
            issuedAt: issuedAt,
            version: version,
            signature: signature,
            status: STATUS_ACTIVE,
            supersededBy: "",
            previousNo: previousNo,
            revokeReason: "",
            exists: true
        });
        hashIndex[keccak256(bytes(fileHash))].push(evidenceNo);

        if (bytes(previousNo).length > 0) {
            bytes32 previousKey = keccak256(bytes(previousNo));
            require(records[previousKey].exists, "previous missing");
            require(records[previousKey].status == STATUS_ACTIVE, "previous not active");
            records[previousKey].status = STATUS_SUPERSEDED;
            records[previousKey].supersededBy = evidenceNo;
            emit Superseded(previousNo, evidenceNo);
        }

        emit Issued(evidenceNo, fileHash, issuerId, version);
    }

    function revoke(string calldata evidenceNo, string calldata reason) external {
        bytes32 key = keccak256(bytes(evidenceNo));
        require(records[key].exists, "evidence missing");
        require(records[key].status == STATUS_ACTIVE, "evidence not active");
        records[key].status = STATUS_REVOKED;
        records[key].revokeReason = reason;
        emit Revoked(evidenceNo, reason);
    }

    function getByNo(string calldata evidenceNo)
        external
        view
        returns (
            string memory,
            string memory,
            string memory,
            uint256,
            uint256,
            string memory,
            uint8,
            string memory,
            string memory,
            string memory,
            bool
        )
    {
        Record storage record = records[keccak256(bytes(evidenceNo))];
        return (
            record.evidenceNo,
            record.fileHash,
            record.issuerId,
            record.issuedAt,
            record.version,
            record.signature,
            record.status,
            record.supersededBy,
            record.previousNo,
            record.revokeReason,
            record.exists
        );
    }

    function getNosByHash(string calldata fileHash) external view returns (string[] memory) {
        return hashIndex[keccak256(bytes(fileHash))];
    }

    function exists(string calldata evidenceNo) external view returns (bool) {
        return records[keccak256(bytes(evidenceNo))].exists;
    }
}
