package com.homi.household.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OptimisticLock;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/** DATABASE.md §4.2 {@code households}. The Owner is stored in {@code household_members}. */
@Entity
@Table(name = "households")
@EntityListeners(AuditingEntityListener.class)
public class Household {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(name = "invite_code", nullable = false)
    private String inviteCode;

    @Column(nullable = false)
    private String timezone;

    @Enumerated(EnumType.STRING)
    @Column(name = "dietary_preference")
    private Diet dietaryPreference;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "preferred_cuisines", nullable = false, columnDefinition = "text[]")
    private List<String> preferredCuisines = new ArrayList<>();

    /**
     * Rule toggles, saved through {@code HouseholdRuleSettings}. Not part of the settings form, so a
     * change does not move {@code version} and make an open form stale.
     */
    @OptimisticLock(excluded = true)
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "disabled_rules", nullable = false, columnDefinition = "text[]")
    private List<String> disabledRules = new ArrayList<>();

    @Column(name = "next_member_colour", nullable = false)
    private short nextMemberColour;

    @Version
    @Column(nullable = false)
    private int version;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Household() {
    }

    public Household(String name, String timezone, String inviteCode) {
        this.id = UUID.randomUUID();
        this.name = Objects.requireNonNull(name);
        this.timezone = Objects.requireNonNull(timezone);
        this.inviteCode = Objects.requireNonNull(inviteCode);
        this.nextMemberColour = 1;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getInviteCode() {
        return inviteCode;
    }

    public String getTimezone() {
        return timezone;
    }

    public Optional<Diet> getDietaryPreference() {
        return Optional.ofNullable(dietaryPreference);
    }

    public List<Cuisine> getPreferredCuisines() {
        return preferredCuisines.stream().map(Cuisine::valueOf).toList();
    }

    public List<String> getDisabledRules() {
        return List.copyOf(disabledRules);
    }

    public void replaceDisabledRules(Collection<String> ruleIds) {
        this.disabledRules = new ArrayList<>(new TreeSet<>(ruleIds));
    }

    public int getVersion() {
        return version;
    }

    public void rename(String newName) {
        this.name = Objects.requireNonNull(newName);
    }

    public void changeTimezone(String newTimezone) {
        this.timezone = Objects.requireNonNull(newTimezone);
    }

    public void changeDietaryPreference(Diet diet) {
        this.dietaryPreference = diet;
    }

    public void changePreferredCuisines(Collection<Cuisine> cuisines) {
        this.preferredCuisines = new ArrayList<>(cuisines.stream().map(Enum::name).toList());
    }

    public void replaceInviteCode(String newCode) {
        this.inviteCode = Objects.requireNonNull(newCode);
    }

    /** Takes the next member colour and advances the counter (DESIGN §3.5). */
    public int takeNextColour() {
        int colour = nextMemberColour;
        nextMemberColour = (short) HouseholdRules.nextColour(colour);
        return colour;
    }
}
