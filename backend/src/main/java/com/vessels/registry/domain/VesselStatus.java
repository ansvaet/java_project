package com.vessels.registry.domain;


public enum VesselStatus {
    ACTIVE("В эксплуатации"),
    UNDER_REPAIR("На ремонте"),
    LAID_UP("В отстое"),
    SCRAPPED("Списано");

    private final String displayName;

    VesselStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
