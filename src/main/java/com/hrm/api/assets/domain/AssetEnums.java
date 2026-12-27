package com.hrm.api.assets.domain;

public final class AssetEnums {

    private AssetEnums() {}

    /** Assigned is set only by the assign action and cleared by the return action. */
    public enum AssetStatus { Available, Assigned, UnderRepair, Retired, Lost }

    public enum AssetCondition { New, Good, Fair, Damaged }
}
