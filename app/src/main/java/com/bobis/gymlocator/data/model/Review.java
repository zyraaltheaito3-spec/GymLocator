package com.bobis.gymlocator.data.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

public class Review {

    @DocumentId
    private String id;

    private String gymId;
    private String userId;
    private String userName;
    private double rating;
    private String comment;

    @ServerTimestamp
    private Date createdAt;

    public Review() {
    }

    public Review(String gymId, String userId, String userName, double rating, String comment) {
        this.gymId = gymId;
        this.userId = userId;
        this.userName = userName;
        this.rating = rating;
        this.comment = comment;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getGymId() { return gymId; }
    public void setGymId(String gymId) { this.gymId = gymId; }


    public String getUserName() { return userName; }

    public double getRating() { return rating; }

    public String getComment() { return comment; }

    public Date getCreatedAt() { return createdAt; }
}
