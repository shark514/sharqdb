package com.sharqdb.config;

import com.sharqdb.quantum.AzureQuantumClient;
import com.sharqdb.quantum.LocalSimulator;
import com.sharqdb.quantum.QuantumExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Configures the QuantumExecutor based on application properties.
 *
 * <p>Set sharqdb.executor=local for development (default).
 * Set sharqdb.executor=azure to use Azure Quantum (IonQ).</p>
 */
@Configuration
public class QuantumConfig {

    private static final Logger log = LoggerFactory.getLogger(QuantumConfig.class);

    @Value("${sharqdb.executor:local}")
    private String executorType;

    @Value("${sharqdb.azure.endpoint:}")
    private String azureEndpoint;

    @Value("${sharqdb.azure.subscription-id:}")
    private String azureSubscriptionId;

    @Value("${sharqdb.azure.resource-group:}")
    private String azureResourceGroup;

    @Value("${sharqdb.azure.workspace:}")
    private String azureWorkspace;

    @Value("${sharqdb.azure.api-key:}")
    private String azureApiKey;

    @Value("${sharqdb.azure.target:ionq.simulator}")
    private String azureTarget;

    @Value("${sharqdb.azure.shots:100}")
    private int azureShots;

    @Bean
    @Primary
    public QuantumExecutor quantumExecutor() {
        if ("azure".equalsIgnoreCase(executorType)) {
            if (azureEndpoint.isEmpty() || azureApiKey.isEmpty()) {
                throw new IllegalStateException(
                        "Azure Quantum executor selected but endpoint or API key not configured. " +
                        "Set sharqdb.azure.* properties in application.properties.");
            }
            log.info("Using Azure Quantum executor: target={}, shots={}, workspace={}",
                    azureTarget, azureShots, azureWorkspace);
            return new AzureQuantumClient(azureEndpoint, azureSubscriptionId,
                    azureResourceGroup, azureWorkspace, azureApiKey, azureTarget, azureShots);
        }

        log.info("Using local simulator");
        return new LocalSimulator();
    }
}
