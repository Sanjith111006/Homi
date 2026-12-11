package com.homi.tasks.domain;

import com.homi.common.time.RecurrenceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** DATABASE.md §4.3 {@code task_templates}: seeded, read-only system data (FR-TASK-07). */
@Entity
@Immutable
@Table(name = "task_templates")
public class TaskTemplate {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String code;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_recurrence_type", nullable = false)
    private RecurrenceType defaultRecurrenceType;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, columnDefinition = "text[]")
    private List<String> steps;

    @Column(name = "sort_order", nullable = false)
    private short sortOrder;

    protected TaskTemplate() {
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public RecurrenceType getDefaultRecurrenceType() {
        return defaultRecurrenceType;
    }

    public List<String> getSteps() {
        return List.copyOf(steps);
    }
}
