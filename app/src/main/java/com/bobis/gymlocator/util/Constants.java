package com.bobis.gymlocator.util;

public final class Constants {
    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_GYMS = "gyms";
    public static final String COLLECTION_REVIEWS = "reviews";
    public static final String COLLECTION_VERIFICATIONS = "verifications";

    public static final double CALACA_CENTER_LAT = 13.9333;
    public static final double CALACA_CENTER_LNG = 120.8167;
    public static final double DEFAULT_RADIUS_KM = 20.0;

    public static final String[] AMENITIES = new String[]{
            "Showers", "AC", "Parking", "Lockers", "Personal Trainer",
            "Sauna", "Yoga", "Pool", "24/7", "Wi-Fi"
    };

    public static final String[] DAYS = new String[]{
            "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"
    };

    private Constants() {}
}
