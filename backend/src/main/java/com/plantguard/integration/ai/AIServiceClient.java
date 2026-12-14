package com.plantguard.integration.ai;

import com.plantguard.common.exception.AIServiceException;
import com.plantguard.integration.ai.dto.FastApiExtractNotesRequest;
import com.plantguard.integration.ai.dto.FastApiExtractNotesResponse;
import com.plantguard.integration.ai.dto.FastApiPlaybookRequest;
import com.plantguard.integration.ai.dto.FastApiPlaybookResponse;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * HTTP client for the Python FastAPI + LangChain microservice.
 */
@Component
public class AIServiceClient {

    private static final Logger log = LoggerFactory.getLogger(AIServiceClient.class);

    private final RestClient restClient;

    public AIServiceClient(@Qualifier("aiRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public FastApiExtractNotesResponse extractNotes(FastApiExtractNotesRequest request) {
        FastApiExtractNotesResponse response = postJson("/ai/extract-notes", request, FastApiExtractNotesResponse.class);
        if (response == null
            || isBlank(response.asset())
            || isBlank(response.symptom())
            || isBlank(response.severity())) {
            throw new AIServiceException(
                "Invalid AI shift-note extraction response: missing required fields",
                HttpStatus.BAD_GATEWAY
            );
        }
        return response;
    }

    public FastApiPlaybookResponse generatePlaybook(FastApiPlaybookRequest request) {
        FastApiPlaybookResponse response = postJson("/ai/generate-playbook", request, FastApiPlaybookResponse.class);
        if (response == null
            || isBlank(response.incident_summary())
            || isBlank(response.expected_impact())
            || response.root_cause_hypotheses() == null
            || response.what_if_scenarios() == null
            || response.mitigation_actions() == null) {
            throw new AIServiceException(
                "Invalid AI playbook response: missing required fields",
                HttpStatus.BAD_GATEWAY
            );
        }
        return response;
    }

    private <T> T postJson(String path, Object body, Class<T> responseType) {
        try {
            return restClient.post()
                .uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(responseType);
        } catch (RestClientResponseException ex) {
            log.warn("AI service returned HTTP {} for {}", ex.getStatusCode().value(), path);
            throw new AIServiceException(
                "AI service returned HTTP " + ex.getStatusCode().value(),
                HttpStatus.BAD_GATEWAY,
                ex
            );
        } catch (ResourceAccessException ex) {
            if (isTimeout(ex)) {
                log.warn("AI service timed out calling {}", path);
                throw new AIServiceException("AI service request timed out", HttpStatus.GATEWAY_TIMEOUT, ex);
            }
            log.warn("AI service unavailable at {}: {}", path, ex.getMessage());
            throw new AIServiceException("AI service is unavailable", HttpStatus.BAD_GATEWAY, ex);
        } catch (RestClientException ex) {
            log.warn("Malformed or unreadable response received from AI service at {}", path);
            throw new AIServiceException("Malformed JSON received from AI service", HttpStatus.BAD_GATEWAY, ex);
        }
    }

    private boolean isTimeout(Throwable ex) {
        Throwable cur = ex;
        while (cur != null) {
            if (cur instanceof SocketTimeoutException || cur instanceof HttpTimeoutException) {
                return true;
            }
            cur = cur.getCause();
        }
        return false;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
