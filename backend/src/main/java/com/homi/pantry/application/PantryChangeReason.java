package com.homi.pantry.application;

/** Why a pantry quantity changed (FR-PAN-08, {@code pantry_log.reason}). */
public enum PantryChangeReason {
    MANUAL, COOKED, SHOPPING, DISCARDED, UNDO
}
