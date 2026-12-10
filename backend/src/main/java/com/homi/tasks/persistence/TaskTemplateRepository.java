package com.homi.tasks.persistence;

import com.homi.tasks.domain.TaskTemplate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** System reference data, not household-owned, so lookup by ID is allowed. */
public interface TaskTemplateRepository extends JpaRepository<TaskTemplate, UUID> {

    @Query("select t from TaskTemplate t order by t.sortOrder, t.name")
    List<TaskTemplate> findAllInDisplayOrder();
}
