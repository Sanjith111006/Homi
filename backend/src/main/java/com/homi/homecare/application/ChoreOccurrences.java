package com.homi.homecare.application;

import com.homi.homecare.domain.Chore;
import com.homi.homecare.domain.ChoreOccurrence;
import com.homi.homecare.domain.ChoreSchedule;
import com.homi.homecare.domain.OccurrenceStatus;
import com.homi.homecare.persistence.ChoreOccurrenceRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Generates chore occurrences for today and the next 6 days (DATABASE.md §4.4). Idempotent: the
 * unique {@code (chore_id, scheduled_date)} pair means a date is never generated twice (NFR-REL-01).
 */
@Component
class ChoreOccurrences {

    private final ChoreOccurrenceRepository occurrences;

    ChoreOccurrences(ChoreOccurrenceRepository occurrences) {
        this.occurrences = occurrences;
    }

    /** @return number of occurrences created; none for a paused chore (FR-CHORE-08) */
    int generate(Chore chore, LocalDate today, ZoneId zone) {
        if (!chore.isActive()) {
            return 0;
        }
        List<ChoreOccurrence> created = ChoreSchedule.datesToGenerate(chore.getRecurrence(), chore.getStartDate(), today)
                .stream()
                .filter(date -> !occurrences.existsByChoreIdAndScheduledDate(chore.getId(), date))
                .map(date -> ChoreOccurrence.generate(chore, date, zone))
                .toList();
        occurrences.saveAll(created);
        return created.size();
    }

    /** API.md §8.5: editing a chore regenerates its future pending occurrences; done ones are kept. */
    void regenerate(Chore chore, LocalDate today, ZoneId zone) {
        List<ChoreOccurrence> futurePending = occurrences
                .findByHouseholdIdAndChoreIdAndScheduledDateGreaterThanEqual(chore.getHouseholdId(), chore.getId(),
                        today).stream()
                .filter(occurrence -> occurrence.getStatus() == OccurrenceStatus.PENDING)
                .toList();
        occurrences.deleteAll(futurePending);
        occurrences.flush();
        generate(chore, today, zone);
    }
}
