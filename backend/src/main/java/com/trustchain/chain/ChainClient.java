package com.trustchain.chain;

import java.util.List;

public interface ChainClient {

    boolean available();

    ChainTxResult issue(
            String evidenceNo,
            String fileHash,
            String issuerId,
            long issuedAt,
            long version,
            String signature,
            String previousNo
    );

    ChainTxResult revoke(String evidenceNo, String reason);

    ChainEvidence getByNo(String evidenceNo);

    List<String> getNosByHash(String fileHash);
}
