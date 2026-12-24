package com.trustchain.chain;

import com.trustchain.config.TrustChainProperties;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ResourceLoader;

@Configuration
public class ChainConfig {

    @Bean
    public ChainClient chainClient(TrustChainProperties properties, ResourceLoader resourceLoader) {
        if (!properties.getChain().isEnabled()) {
            return new DisabledChainClient();
        }
        return new FiscoBcosChainClient(properties, resourceLoader);
    }

    @Bean
    public ApplicationRunner chainAndSignerInitializer(ChainClient chainClient, EvidenceSigner evidenceSigner) {
        return (ApplicationArguments args) -> {
            evidenceSigner.init();
            if (chainClient instanceof FiscoBcosChainClient fiscoClient) {
                fiscoClient.start();
            }
        };
    }
}
