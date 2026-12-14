package com.plantguard.integration.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for connecting Spring Boot to the Python FastAPI AI service.
 */
@ConfigurationProperties(prefix = "plantguard.ai")
public class AIServiceProperties {

    private String baseUrl = "http://localhost:8000";
    private long connectTimeoutMs = 3000L;
    private long readTimeoutMs = 15000L;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public long getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(long connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }

    public long getReadTimeoutMs() {
        return readTimeoutMs;
    }

    public void setReadTimeoutMs(long readTimeoutMs) {
        this.readTimeoutMs = readTimeoutMs;
    }
}
