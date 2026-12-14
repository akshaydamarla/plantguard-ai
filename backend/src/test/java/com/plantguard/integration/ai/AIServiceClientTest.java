package com.plantguard.integration.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.plantguard.common.exception.AIServiceException;
import com.plantguard.integration.ai.dto.FastApiExtractNotesRequest;
import com.plantguard.integration.ai.dto.FastApiExtractNotesResponse;
import com.plantguard.integration.ai.dto.FastApiPlaybookRequest;
import com.plantguard.integration.ai.dto.FastApiPlaybookResponse;
import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class AIServiceClientTest {

    private MockRestServiceServer mockServer;
    private AIServiceClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:8000");
        this.mockServer = MockRestServiceServer.bindTo(builder).build();
        this.client = new AIServiceClient(builder.build());
    }

    @Test
    void extractNotesParsesValidFastApiResponse() {
        mockServer.expect(requestTo("http://localhost:8000/ai/extract-notes"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("""
                {
                  "asset": "CNC machine 101",
                  "symptom": "vibrating unusually and temperature has increased",
                  "severity": "MEDIUM"
                }
                """, MediaType.APPLICATION_JSON));

        FastApiExtractNotesResponse response = client.extractNotes(
            new FastApiExtractNotesRequest("line-uuid", "MORNING", "CNC vibrating")
        );

        assertThat(response.asset()).isEqualTo("CNC machine 101");
        assertThat(response.severity()).isEqualTo("MEDIUM");
        mockServer.verify();
    }

    @Test
    void generatePlaybookParsesValidFastApiResponse() {
        mockServer.expect(requestTo("http://localhost:8000/ai/generate-playbook"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("""
                {
                  "incident_summary": "Spindle bearing wear suspected on CNC 101",
                  "root_cause_hypotheses": ["Bearing degradation"],
                  "what_if_scenarios": ["Failure within 90 mins if load continues"],
                  "mitigation_actions": ["Reroute 30% batch to Line 3"],
                  "expected_impact": "Protects SLA dispatch"
                }
                """, MediaType.APPLICATION_JSON));

        FastApiPlaybookResponse response = client.generatePlaybook(
            new FastApiPlaybookRequest("inc-uuid", "CNC 101", "HIGH", "High vibration", "20% slowdown", "None")
        );

        assertThat(response.incident_summary()).contains("Spindle bearing");
        assertThat(response.mitigation_actions()).containsExactly("Reroute 30% batch to Line 3");
        mockServer.verify();
    }

    @Test
    void extractNotesRejectsMissingRequiredFields() {
        mockServer.expect(requestTo("http://localhost:8000/ai/extract-notes"))
            .andRespond(withSuccess("""
                {
                  "asset": "",
                  "symptom": "noise",
                  "severity": "HIGH"
                }
                """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.extractNotes(new FastApiExtractNotesRequest("1", "DAY", "noise")))
            .isInstanceOf(AIServiceException.class)
            .extracting(e -> ((AIServiceException) e).getStatus())
            .isEqualTo(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void handlesMalformedJsonFromFastApi() {
        mockServer.expect(requestTo("http://localhost:8000/ai/extract-notes"))
            .andRespond(withSuccess("{not valid json", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.extractNotes(new FastApiExtractNotesRequest("1", "DAY", "noise")))
            .isInstanceOf(AIServiceException.class)
            .extracting(e -> ((AIServiceException) e).getStatus())
            .isEqualTo(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void handlesFastApiServerError() {
        mockServer.expect(requestTo("http://localhost:8000/ai/generate-playbook"))
            .andRespond(withServerError());

        assertThatThrownBy(() -> client.generatePlaybook(
            new FastApiPlaybookRequest("1", "CNC", "HIGH", "vib", "impact", "hist")
        ))
            .isInstanceOf(AIServiceException.class)
            .extracting(e -> ((AIServiceException) e).getStatus())
            .isEqualTo(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void handlesTimeoutAndUnavailableFastApi() {
        mockServer.expect(requestTo("http://localhost:8000/ai/extract-notes"))
            .andRespond(request -> {
                throw new SocketTimeoutException("Read timed out");
            });

        assertThatThrownBy(() -> client.extractNotes(new FastApiExtractNotesRequest("1", "DAY", "noise")))
            .isInstanceOf(AIServiceException.class)
            .extracting(e -> ((AIServiceException) e).getStatus())
            .isEqualTo(HttpStatus.GATEWAY_TIMEOUT);

        mockServer.reset();
        mockServer.expect(requestTo("http://localhost:8000/ai/extract-notes"))
            .andRespond(request -> {
                throw new ConnectException("Connection refused");
            });

        assertThatThrownBy(() -> client.extractNotes(new FastApiExtractNotesRequest("1", "DAY", "noise")))
            .isInstanceOf(AIServiceException.class)
            .extracting(e -> ((AIServiceException) e).getStatus())
            .isEqualTo(HttpStatus.BAD_GATEWAY);
    }
}
