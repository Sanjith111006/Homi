package com.homi.tasks.domain;

/** How a task was created. {@code RULE} tasks show the HOMI tag (DESIGN §7.13). */
public enum TaskSource {
    MANUAL,
    TEMPLATE,
    RULE
}
