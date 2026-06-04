package com.bobis.gymlocator.data.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class UserProfile {

    public static final String ROLE_USER = "USER";
    public static final String ROLE_OWNER = "OWNER";

    @DocumentId
    private String uid;

    private String displayName;
    private String email;
    private String role = ROLE_USER;
    private List<String> favorites = new ArrayList<>();

    public UserProfile() {
    }

    public UserProfile(String uid, String displayName, String email, String role) {
        this.uid = uid;
        this.displayName = displayName;
        this.email = email;
        this.role = role;
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public List<String> getFavorites() { return favorites; }

    public boolean isOwner() {
        return ROLE_OWNER.equalsIgnoreCase(role);
    }
}
