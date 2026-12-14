package com.plantguard.integration.ai.entity;

import com.plantguard.operations.shift.entity.ShiftNote;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "shift_note_extractions")
public class ShiftNoteExtraction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shift_note_id", nullable = false, unique = true)
    private ShiftNote shiftNote;

    @Column(name = "extracted_asset", nullable = false, length = 200)
    private String extractedAsset;

    @Column(name = "extracted_symptom", nullable = false, columnDefinition = "TEXT")
    private String extractedSymptom;

    @Column(name = "extracted_severity", nullable = false, length = 20)
    private String extractedSeverity;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_response", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> rawResponse = new HashMap<>();

    @Column(name = "extracted_at", nullable = false, updatable = false)
    private Instant extractedAt;

    protected ShiftNoteExtraction() {
    }

    public ShiftNoteExtraction(
        ShiftNote shiftNote,
        String extractedAsset,
        String extractedSymptom,
        String extractedSeverity,
        Map<String, Object> rawResponse
    ) {
        this.shiftNote = shiftNote;
        this.extractedAsset = extractedAsset;
        this.extractedSymptom = extractedSymptom;
        this.extractedSeverity = extractedSeverity;
        if (rawResponse != null) {
            this.rawResponse = new HashMap<>(rawResponse);
        }
    }

    @PrePersist
    protected void onCreate() {
        if (this.extractedAt == null) {
            this.extractedAt = Instant.now();
        }
        if (this.rawResponse == null) {
            this.rawResponse = new HashMap<>();
        }
    }

    public UUID getId() {
        return id;
    }

    public ShiftNote getShiftNote() {
        return shiftNote;
    }

    public String getExtractedAsset() {
        return extractedAsset;
    }

    public String getExtractedSymptom() {
        return extractedSymptom;
    }

    public String getExtractedSeverity() {
        return extractedSeverity;
    }

    public Map<String, Object> getRawResponse() {
        return rawResponse;
    }

    public Instant getExtractedAt() {
        return extractedAt;
    }
}
