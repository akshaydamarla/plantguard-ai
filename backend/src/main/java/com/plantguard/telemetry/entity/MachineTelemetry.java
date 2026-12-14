package com.plantguard.telemetry.entity;

import com.plantguard.machine.entity.Machine;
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
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Time-series sensor and performance reading for a machine mapped to {@code machine_telemetry}.
 */
@Entity
@Table(name = "machine_telemetry")
public class MachineTelemetry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "machine_id", nullable = false)
    private Machine machine;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(name = "ingested_at", nullable = false, updatable = false)
    private Instant ingestedAt;

    @Column(name = "temperature_c", precision = 8, scale = 2)
    private BigDecimal temperatureC;

    @Column(name = "vibration_mm_s", precision = 8, scale = 3)
    private BigDecimal vibrationMmS;

    @Column(name = "pressure_bar", precision = 8, scale = 2)
    private BigDecimal pressureBar;

    @Column(name = "motor_current_a", precision = 8, scale = 2)
    private BigDecimal motorCurrentA;

    @Column(name = "spindle_speed_rpm")
    private Integer spindleSpeedRpm;

    @Column(name = "power_kw", precision = 8, scale = 2)
    private BigDecimal powerKw;

    @Column(name = "output_units_per_hour")
    private Integer outputUnitsPerHour;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 30)
    private TelemetrySourceType sourceType = TelemetrySourceType.SIMULATOR;

    @Enumerated(EnumType.STRING)
    @Column(name = "quality_status", nullable = false, length = 20)
    private TelemetryQualityStatus qualityStatus = TelemetryQualityStatus.VALID;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_payload", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> rawPayload = new HashMap<>();

    protected MachineTelemetry() {
    }

    public MachineTelemetry(Machine machine, Instant recordedAt) {
        this.machine = machine;
        this.recordedAt = recordedAt;
    }

    @PrePersist
    protected void onPersist() {
        if (this.ingestedAt == null) {
            this.ingestedAt = Instant.now();
        }
        if (this.rawPayload == null) {
            this.rawPayload = new HashMap<>();
        }
        if (this.sourceType == null) {
            this.sourceType = TelemetrySourceType.SIMULATOR;
        }
        if (this.qualityStatus == null) {
            this.qualityStatus = TelemetryQualityStatus.VALID;
        }
    }

    public UUID getId() {
        return id;
    }

    public Machine getMachine() {
        return machine;
    }

    public void setMachine(Machine machine) {
        this.machine = machine;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }

    public Instant getIngestedAt() {
        return ingestedAt;
    }

    public void setIngestedAt(Instant ingestedAt) {
        this.ingestedAt = ingestedAt;
    }

    public BigDecimal getTemperatureC() {
        return temperatureC;
    }

    public void setTemperatureC(BigDecimal temperatureC) {
        this.temperatureC = temperatureC;
    }

    public BigDecimal getVibrationMmS() {
        return vibrationMmS;
    }

    public void setVibrationMmS(BigDecimal vibrationMmS) {
        this.vibrationMmS = vibrationMmS;
    }

    public BigDecimal getPressureBar() {
        return pressureBar;
    }

    public void setPressureBar(BigDecimal pressureBar) {
        this.pressureBar = pressureBar;
    }

    public BigDecimal getMotorCurrentA() {
        return motorCurrentA;
    }

    public void setMotorCurrentA(BigDecimal motorCurrentA) {
        this.motorCurrentA = motorCurrentA;
    }

    public Integer getSpindleSpeedRpm() {
        return spindleSpeedRpm;
    }

    public void setSpindleSpeedRpm(Integer spindleSpeedRpm) {
        this.spindleSpeedRpm = spindleSpeedRpm;
    }

    public BigDecimal getPowerKw() {
        return powerKw;
    }

    public void setPowerKw(BigDecimal powerKw) {
        this.powerKw = powerKw;
    }

    public Integer getOutputUnitsPerHour() {
        return outputUnitsPerHour;
    }

    public void setOutputUnitsPerHour(Integer outputUnitsPerHour) {
        this.outputUnitsPerHour = outputUnitsPerHour;
    }

    public TelemetrySourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(TelemetrySourceType sourceType) {
        this.sourceType = sourceType;
    }

    public TelemetryQualityStatus getQualityStatus() {
        return qualityStatus;
    }

    public void setQualityStatus(TelemetryQualityStatus qualityStatus) {
        this.qualityStatus = qualityStatus;
    }

    public Map<String, Object> getRawPayload() {
        return rawPayload;
    }

    public void setRawPayload(Map<String, Object> rawPayload) {
        this.rawPayload = rawPayload;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MachineTelemetry other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "MachineTelemetry{id=" + id + ", recordedAt=" + recordedAt + ", qualityStatus=" + qualityStatus + "}";
    }
}
