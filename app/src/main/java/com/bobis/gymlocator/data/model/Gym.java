package com.bobis.gymlocator.data.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Gym {

    @DocumentId
    private String id;

    private String name;
    private String address;
    private GeoPoint geo;

    private double dailyFee;
    private double monthlyFee;
    private double annualFee;

    private List<String> photos = new ArrayList<>();
    private List<String> amenities = new ArrayList<>();

    private Map<String, String> hours = new HashMap<>();

    private String ownerId;
    private boolean verified;
    private String businessPermitUrl;

    private double rating;
    private long reviewCount;

    @ServerTimestamp
    private Date feesLastUpdated;

    @ServerTimestamp
    private Date createdAt;

    private long profileViews;
    private long saves;
    private long directionClicks;

    private boolean promoActive;
    private String promoText;

    private boolean sample;

    public Gym() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public GeoPoint getGeo() { return geo; }
    public void setGeo(GeoPoint geo) { this.geo = geo; }

    public double getDailyFee() { return dailyFee; }
    public void setDailyFee(double dailyFee) { this.dailyFee = dailyFee; }

    public double getMonthlyFee() { return monthlyFee; }
    public void setMonthlyFee(double monthlyFee) { this.monthlyFee = monthlyFee; }

    public double getAnnualFee() { return annualFee; }
    public void setAnnualFee(double annualFee) { this.annualFee = annualFee; }

    public List<String> getPhotos() { return photos; }
    public void setPhotos(List<String> photos) { this.photos = photos; }

    public List<String> getAmenities() { return amenities; }
    public void setAmenities(List<String> amenities) { this.amenities = amenities; }

    public Map<String, String> getHours() { return hours; }
    public void setHours(Map<String, String> hours) { this.hours = hours; }

    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }

    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }

    public String getBusinessPermitUrl() { return businessPermitUrl; }
    public void setBusinessPermitUrl(String businessPermitUrl) { this.businessPermitUrl = businessPermitUrl; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public long getReviewCount() { return reviewCount; }
    public void setReviewCount(long reviewCount) { this.reviewCount = reviewCount; }

    public Date getFeesLastUpdated() { return feesLastUpdated; }

    public Date getCreatedAt() { return createdAt; }

    public long getProfileViews() { return profileViews; }

    public long getSaves() { return saves; }

    public long getDirectionClicks() { return directionClicks; }

    public boolean isPromoActive() { return promoActive; }

    public String getPromoText() { return promoText; }

    public boolean isSample() { return sample; }
    public void setSample(boolean sample) { this.sample = sample; }

    @Exclude
    public String getFirstPhoto() {
        return (photos != null && !photos.isEmpty()) ? photos.get(0) : null;
    }

    @Exclude
    public double getLatitude() { return geo == null ? 0.0 : geo.getLatitude(); }

    @Exclude
    public double getLongitude() { return geo == null ? 0.0 : geo.getLongitude(); }
}
