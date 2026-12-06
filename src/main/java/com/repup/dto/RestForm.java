package com.repup.dto;

/**
 * Default rest times from Settings (FR-17), in seconds. {@code null} means
 * "use the programme default for my goal" (for example 90 s / 60 s for muscle).
 */
public record RestForm(Integer compoundSeconds, Integer isolationSeconds) {

    /** The choices offered in the drop-downs; anything else is rejected. */
    public static final java.util.List<Integer> CHOICES = java.util.List.of(45, 60, 90, 120, 150, 180, 240, 300);

    public boolean isValid() {
        return (compoundSeconds == null || CHOICES.contains(compoundSeconds))
                && (isolationSeconds == null || CHOICES.contains(isolationSeconds));
    }
}
