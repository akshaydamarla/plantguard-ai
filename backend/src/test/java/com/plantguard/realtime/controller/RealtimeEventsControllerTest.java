package com.plantguard.realtime.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.plantguard.common.exception.GlobalExceptionHandler;
import com.plantguard.realtime.service.SseEmitterService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@WebMvcTest(RealtimeEventsController.class)
@Import(GlobalExceptionHandler.class)
class RealtimeEventsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SseEmitterService sseEmitterService;

    @Test
    void streamAndCountEndpointsRespondCleanly() throws Exception {
        UUID plantId = UUID.randomUUID();
        when(sseEmitterService.subscribe(plantId)).thenReturn(new SseEmitter(1000L));
        when(sseEmitterService.getActiveSubscriberCount()).thenReturn(2);

        mockMvc.perform(get("/api/v1/events/stream")
                .param("plantId", plantId.toString())
                .accept(MediaType.TEXT_EVENT_STREAM))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/events/subscribers/count"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.activeSubscribers").value(2));
    }
}
