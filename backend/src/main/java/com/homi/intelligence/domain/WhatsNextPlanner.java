package com.homi.intelligence.domain;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * "What's Next?" (FR-INT-03, US-70): the top 3 actions for a user right now, in the PRD's
 * priority order, each with a one-line reason. Pure: the service gathers the inputs.
 */
public final class WhatsNextPlanner {

    public static final int MAX_ITEMS = 3;
    /** FR-INT-03 item 3: due within the next 60 minutes. */
    public static final Duration DUE_SOON = Duration.ofMinutes(60);
    /** FR-INT-03 item 5: suggest a grocery run from 5 unbought items. */
    public static final int GROCERY_RUN_MIN_OPEN_ITEMS = 5;

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private WhatsNextPlanner() {
    }

    public static List<Item> plan(Inputs inputs) {
        List<Candidate> candidates = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        inputs.overdue().stream()
                .sorted(Comparator.comparing(Due::isHighPriority).reversed().thenComparing(Due::dueAt))
                .filter(due -> seen.add(due.id()))
                .forEach(due -> candidates.add(dueCandidate(due, overdueReason(due, inputs.now()), Severity.DANGER)));
        inputs.nextSteps().stream()
                .filter(step -> seen.add(step.stepId()))
                .forEach(step -> candidates.add(new Candidate(Kind.STEP, step.stepTitle(),
                        "Next step of " + step.taskTitle(), Severity.INFO, step.stepId(), taskPath(step.taskId()),
                        QuickAction.COMPLETE_TASK)));
        inputs.dueSoon().stream()
                .sorted(Comparator.comparing(Due::dueAt))
                .filter(due -> seen.add(due.id()))
                .forEach(due -> candidates.add(dueCandidate(due, dueSoonReason(due, inputs.now()), Severity.ATTENTION)));
        inputs.expiringToday().forEach(item -> candidates.add(expiringCandidate(item)));
        if (inputs.lowStockCount() > 0 && inputs.openShoppingItems() >= GROCERY_RUN_MIN_OPEN_ITEMS) {
            candidates.add(new Candidate(Kind.GROCERY_RUN, "Time for a grocery run",
                    inputs.openShoppingItems() + " items on your Shopping list", Severity.INFO, null,
                    "/kitchen/shopping", QuickAction.OPEN));
        }
        List<Candidate> top = candidates.subList(0, Math.min(MAX_ITEMS, candidates.size()));
        return IntStream.range(0, top.size())
                .mapToObj(index -> top.get(index).ranked(index + 1))
                .toList();
    }

    private static Candidate dueCandidate(Due due, String reason, Severity severity) {
        if (due.kind() == Kind.CHORE) {
            return new Candidate(Kind.CHORE, due.title(), reason, severity, due.id(), "/homecare",
                    QuickAction.COMPLETE_CHORE);
        }
        return new Candidate(Kind.TASK, due.title(), reason, severity, due.id(), taskPath(due.id()),
                QuickAction.COMPLETE_TASK);
    }

    private static Candidate expiringCandidate(Expiring item) {
        if (item.recipeId() == null) {
            return new Candidate(Kind.EXPIRING_ITEM, item.name() + " expires today", "Use it today",
                    Severity.ATTENTION, item.pantryItemId(), "/kitchen/pantry", QuickAction.OPEN);
        }
        return new Candidate(Kind.EXPIRING_ITEM, item.name() + " expires today", "Try " + item.recipeName(),
                Severity.ATTENTION, item.pantryItemId(), "/kitchen/recipes/" + item.recipeId(), QuickAction.OPEN);
    }

    static String overdueReason(Due due, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        if (due.dueDate().equals(today) && due.dueTime() != null) {
            return "Was due at " + TIME.format(due.dueTime());
        }
        if (due.dueDate().equals(today.minusDays(1))) {
            return "Was due yesterday";
        }
        return "Overdue since " + DAY.format(due.dueDate());
    }

    static String dueSoonReason(Due due, LocalDateTime now) {
        long minutes = Math.max(0, Duration.between(now, due.dueAt()).toMinutes());
        return minutes == 0 ? "Due now" : "Due in " + minutes + " min";
    }

    private static String taskPath(UUID taskId) {
        return "/day/task/" + taskId;
    }

    /** API.md §7.7 {@code WhatsNextItem.kind}. */
    public enum Kind {
        TASK, STEP, CHORE, EXPIRING_ITEM, GROCERY_RUN
    }

    /** DESIGN §3.3 reason colours. */
    public enum Severity {
        DANGER, ATTENTION, INFO
    }

    public enum QuickAction {
        COMPLETE_TASK, COMPLETE_CHORE, OPEN
    }

    /**
     * A task or chore with a due date. A missing time counts as the start of the day for ordering.
     *
     * @param kind {@link Kind#TASK} or {@link Kind#CHORE}
     */
    public record Due(Kind kind, UUID id, String title, LocalDate dueDate, LocalTime dueTime, boolean isHighPriority) {

        public Due {
            Objects.requireNonNull(kind);
            Objects.requireNonNull(id);
            Objects.requireNonNull(dueDate);
        }

        LocalDateTime dueAt() {
            return dueDate.atTime(dueTime == null ? LocalTime.MIN : dueTime);
        }
    }

    public record Step(UUID taskId, String taskTitle, UUID stepId, String stepTitle) {
    }

    /** A pantry item expiring today with the best recipe using it, if any. */
    public record Expiring(UUID pantryItemId, String name, UUID recipeId, String recipeName) {
    }

    public record Inputs(LocalDateTime now, List<Due> overdue, List<Step> nextSteps, List<Due> dueSoon,
                         List<Expiring> expiringToday, int lowStockCount, long openShoppingItems) {
    }

    /** API.md §7.7 {@code WhatsNextItem}. {@code targetId} is null for a grocery run. */
    public record Item(int rank, Kind kind, String title, String reason, Severity reasonSeverity, UUID targetId,
                       String targetPath, QuickAction quickAction) {
    }

    private record Candidate(Kind kind, String title, String reason, Severity severity, UUID targetId,
                             String targetPath, QuickAction quickAction) {

        Item ranked(int rank) {
            return new Item(rank, kind, title, reason, severity, targetId, targetPath, quickAction);
        }
    }
}
