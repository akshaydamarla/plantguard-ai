package com.plantguard.operations.shift.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.plantguard.common.exception.GlobalExceptionHandler;
import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.operations.shift.dto.ShiftNoteResponse;
import com.plantguard.operations.shift.dto.ShiftResponse;
import com.plantguard.operations.shift.entity.ShiftNoteProcessingStatus;
import com.plantguard.operations.shift.entity.ShiftNoteSourceType;
import com.plantguard.operations.shift.entity.ShiftStatus;
import com.plantguard.operations.shift.service.ShiftService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ShiftController.class)
@Import(GlobalExceptionHandler.class)
class ShiftControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ShiftService shiftService;

    @Test
    void createShiftAndRecordNoteReturn201() throws Exception {
        UUID plantId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        UUID noteId = UUID.randomUUID();
        Instant start = Instant.now().minusSeconds(3600);
        Instant end = start.plusSeconds(28800);

        ShiftResponse shift = new ShiftResponse(
            shiftId, plantId, "PLT-01", "MORNING", start, end, "Anita", 10, 9, ShiftStatus.ACTIVE, Instant.now()
        );
        ShiftNoteResponse note = new ShiftNoteResponse(
            noteId, shiftId, null, null, "OP-1", "Spindle noise increased",
            Instant.now().minusSeconds(30), ShiftNoteSourceType.MANUAL, ShiftNoteProcessingStatus.PENDING, Map.of(), Instant.now()
        );

        when(shiftService.createShift(any())).thenReturn(shift);
        when(shiftService.addShiftNote(eq(shiftId), any())).thenReturn(note);
        when(shiftService.getNotes(ShiftNoteProcessingStatus.PENDING, null)).thenReturn(List.of(note));

        mockMvc.perform(post("/api/v1/shifts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "plantId": "%s",
                      "shiftCode": "MORNING",
                      "startsAt": "%s",
                      "endsAt": "%s",
                      "supervisorName": "Anita",
                      "plannedOperatorCount": 10,
                      "actualOperatorCount": 9,
                      "status": "ACTIVE"
                    }
                    """.formatted(plantId, start, end)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.id").value(shiftId.toString()));

        mockMvc.perform(post("/api/v1/shifts/{shiftId}/notes", shiftId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "authorReference": "OP-1",
                      "noteText": "Spindle noise increased"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.processingStatus").value("PENDING"));

        mockMvc.perform(get("/api/v1/shifts/notes").param("processingStatus", "PENDING"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(noteId.toString()));
    }

    @Test
    void addShiftNoteRejectsBlankNoteText() throws Exception {
        mockMvc.perform(post("/api/v1/shifts/{shiftId}/notes", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "noteText": "   "
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createShiftPropagatesInvalidTimeWindowAs400() throws Exception {
        UUID plantId = UUID.randomUUID();
        Instant now = Instant.now();
        when(shiftService.createShift(any()))
            .thenThrow(new InvalidRequestException("Shift endsAt must be strictly after startsAt"));

        mockMvc.perform(post("/api/v1/shifts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "plantId": "%s",
                      "shiftCode": "NIGHT",
                      "startsAt": "%s",
                      "endsAt": "%s"
                    }
                    """.formatted(plantId, now, now.minusSeconds(60))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
    }
}
