package com.homi.intelligence.domain;

/** DATABASE.md §2.5 {@code rule_id}: the automation rules of PRD §9.8.2, each with its toggle text (US-75). */
public enum RuleId {
    R1("Restock low items", "Add an item to the Shopping list when it runs low."),
    R2("Shop for planned meals", "Add missing ingredients to the Shopping list when you plan a meal."),
    R3("Schedule cooking", "Create a cooking task with a reminder when you plan a meal."),
    R4("Ask after cooking", "Ask whether to update the Pantry when you finish a cooking task."),
    R5("Use cooked ingredients", "Take the ingredients you confirm out of the Pantry after cooking."),
    R6("Warn about expiring food", "Tell the household when food is about to expire and suggest recipes that use it."),
    R7("Remind the next step", "Offer a reminder for the next step of a task, like drying laundry."),
    R8("Offer to reschedule", "Offer new times for tasks that are overdue."),
    R9("Restock the Pantry", "Add bought items to the Pantry when you finish shopping."),
    R10("Iron tomorrow's outfit", "Offer an \"Iron outfit\" task after you pick an outfit."),
    R11("Follow up missed chores", "Tell the assignee and the Owner when a chore is missed.");

    private final String displayName;
    private final String description;

    RuleId(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }
}
