package com.lanezero.car;

/** PERSON 2. The three car classes. The enum name is what is stored in Car.class_type. */
public enum CarType {
    SPORTS("Sports Car"),
    MUSCLE("Muscle Car"),
    SUPER("Super Car");

    private final String displayName;

    CarType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
