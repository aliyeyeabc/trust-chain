package com.trustchain.chain;

import com.trustchain.config.TrustChainProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvidenceSignerTest {

    @TempDir
    Path tempDir;

    @Test
    void signAndVerify() {
        TrustChainProperties properties = new TrustChainProperties();
        properties.getIssuer().setPrivateKeyPath(tempDir.resolve("issuer.pem").toString());
        EvidenceSigner signer = new EvidenceSigner(properties);
        signer.init();

        String payload = EvidenceSigner.payload("EV202612230001", "abc", 1, "default-org", 1798000000L);
        String signature = signer.sign(payload);

        assertTrue(signer.verify(payload, signature));
        assertFalse(signer.verify(payload + "-changed", signature));
    }
}
