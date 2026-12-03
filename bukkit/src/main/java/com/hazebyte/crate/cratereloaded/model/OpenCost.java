package com.hazebyte.crate.cratereloaded.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * What one opening of a crate costs ({@code open-cost} in crate.yml, #562): how many of its keys, experience levels
 * and money. Everything is taken only once the crate actually opens.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpenCost {

    /** Keys (or mystery crate items) used per opening. */
    @Builder.Default
    private int keys = 1;

    /** Experience levels taken per opening. */
    private int xpLevels;

    /** Money taken per opening (needs Vault and an economy plugin). */
    private double money;

    public static OpenCost none() {
        return new OpenCost(1, 0, 0);
    }

    public boolean isDefault() {
        return keys <= 1 && xpLevels <= 0 && money <= 0;
    }
}
