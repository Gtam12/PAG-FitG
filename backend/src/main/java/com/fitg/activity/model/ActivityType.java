package com.fitg.activity.model;

public enum ActivityType {
    RUN("Run"), WALK("Walk"), HIKE("Hike"), RIDE("Ride"), SWIM("Swim"), ROWING("Rowing"),
    ELLIPTICAL("Elliptical"), STRENGTH("Strength training"), HIIT("HIIT"), YOGA("Yoga"),
    SPORTS("Sports"), OTHER("Other");

    private final String displayName;
    ActivityType(String displayName) { this.displayName = displayName; }
    public String displayName() { return displayName; }
}
