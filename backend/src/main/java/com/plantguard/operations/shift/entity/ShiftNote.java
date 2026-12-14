package com.plantguard.operations.shift.entity;

import com.plantguard.machine.entity.Machine;
import com.plantguard.production.entity.ProductionLine;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Operator or supervisor note captured during a shift mapped to {@code shift_notes}.
 */
@Entity
@Table(name = "shift_notes")
public class ShiftNote {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shift_id", nullable = false)
    private Shift shift;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_line_id")
    private ProductionLine productionLine;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "machine_id")
    private Machine machine;

    @Column(name = "author_reference", length = 120)
    private String authorReference;

    @Column(name = "note_text", nullable = false, columnDefinition = "TEXT")
    private String noteText;

    @Column(name = "noted_at", nullable = false)
    private Instant notedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 20)
    private ShiftNoteSourceType sourceType = ShiftNoteSourceType.MANUAL;

    @Enumerated(EnumType.STRING)
    @Column(name = "processing_status", nullable = false, length = 20)
    private ShiftNoteProcessingStatus processingStatus = ShiftNoteProcessingStatus.PENDING;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_payload", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> rawPayload = new HashMap<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ShiftNote() {
    }

    public ShiftNote(
        Shift shift,
        ProductionLine productionLine,
        Machine machine,
        String authorReference,
        String noteText,
        Instant notedAt,
        ShiftNoteSourceType sourceType,
        Map<String, Object> rawPayload
    ) {
        this.shift = shift;
        this.productionLine = productionLine;
        this.machine = machine;
        this.authorReference = authorReference;
        this.noteText = noteText;
        this.notedAt = notedAt;
        if (sourceType != null) {
            this.sourceType = sourceType;
        }
        if (rawPayload != null) {
            this.rawPayload = new HashMap<>(rawPayload);
        }
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.rawPayload == null) {
            this.rawPayload = new HashMap<>();
        }
        if (this.processingStatus == null) {
            this.processingStatus = ShiftNoteProcessingStatus.PENDING;
        }
    }

    public UUID getId() {
        return id;
    }

    public Shift getShift() {
        return shift;
    }

    public ProductionLine getProductionLine() {
        return productionLine;
    }

    public Machine getMachine() {
        return machine;
    }

    public String getAuthorReference() {
        return authorReference;
    }

    public String getNoteText() {
        return noteText;
    }

    public Instant getNotedAt() {
        return notedAt;
    }

    public ShiftNoteSourceType getSourceType() {
        return sourceType;
    }

    public ShiftNoteProcessingStatus getProcessingStatus() {
        return processingStatus;
    }

    public void setProcessingStatus(ShiftNoteProcessingStatus processingStatus) {
        this.processingStatus = processingStatus;
    }

    public Map<String, Object> getRawPayload() {
        return rawPayload;
    }

    public void setRawPayload(Map<String, Object> rawPayload) {
        this.rawPayload = rawPayload;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ShiftNote other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
