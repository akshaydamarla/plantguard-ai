package com.plantguard.operations.shift.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.operations.shift.dto.CreateShiftAssignmentRequest;
import com.plantguard.operations.shift.dto.CreateShiftNoteRequest;
import com.plantguard.operations.shift.dto.CreateShiftRequest;
import com.plantguard.operations.shift.dto.ShiftAssignmentResponse;
import com.plantguard.operations.shift.dto.ShiftNoteResponse;
import com.plantguard.operations.shift.dto.ShiftResponse;
import com.plantguard.operations.shift.entity.ShiftNoteProcessingStatus;
import com.plantguard.operations.shift.entity.ShiftStatus;
import com.plantguard.operations.shift.service.ShiftService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for shifts, operator assignments, and operator shift notes.
 */
@RestController
@RequestMapping("/api/v1/shifts")
public class ShiftController {

    private final ShiftService shiftService;

    public ShiftController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ShiftResponse>> createShift(@Valid @RequestBody CreateShiftRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Shift created successfully", shiftService.createShift(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ShiftResponse>>> getShifts(
        @RequestParam(required = false) UUID plantId,
        @RequestParam(required = false) ShiftStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.getShifts(plantId, status)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ShiftResponse>> getShiftById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.getShiftById(id)));
    }

    @PostMapping("/{shiftId}/assignments")
    public ResponseEntity<ApiResponse<ShiftAssignmentResponse>> addAssignment(
        @PathVariable UUID shiftId,
        @Valid @RequestBody CreateShiftAssignmentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Shift assignment created", shiftService.addAssignment(shiftId, request)));
    }

    @GetMapping("/{shiftId}/assignments")
    public ResponseEntity<ApiResponse<List<ShiftAssignmentResponse>>> getAssignments(@PathVariable UUID shiftId) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.getAssignments(shiftId)));
    }

    @PostMapping("/{shiftId}/notes")
    public ResponseEntity<ApiResponse<ShiftNoteResponse>> addShiftNote(
        @PathVariable UUID shiftId,
        @Valid @RequestBody CreateShiftNoteRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Shift note recorded", shiftService.addShiftNote(shiftId, request)));
    }

    @GetMapping("/{shiftId}/notes")
    public ResponseEntity<ApiResponse<List<ShiftNoteResponse>>> getNotesForShift(@PathVariable UUID shiftId) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.getNotesForShift(shiftId)));
    }

    @GetMapping("/notes")
    public ResponseEntity<ApiResponse<List<ShiftNoteResponse>>> getNotes(
        @RequestParam(required = false) ShiftNoteProcessingStatus processingStatus,
        @RequestParam(required = false) UUID productionLineId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.getNotes(processingStatus, productionLineId)));
    }
}
