package com.mcsp.truematch.data.model;

public class NormalizedScores {
    private Double appUsage;
    private Double distanceWalked;
    private Double mobility;
    private Double dateActivity;
    private Double sleep;
    private Double socialMediaUsage;
    private String updatedAt;
    private Double total;

    public NormalizedScores() {
    }

    // Getters and setters
    public Double getAppUsage() {
        return appUsage;
    }

    public void setAppUsage(Double appOpens) {
        this.appUsage = appOpens;
    }

    public Double getDistanceWalked() {
        return distanceWalked;
    }

    public void setDistanceWalked(Double distanceWalked) {
        this.distanceWalked = distanceWalked;
    }

    public Double getMobility() {
        return mobility;
    }

    public void setMobility(Double mobility) {
        this.mobility = mobility;
    }

    public Double getResponseTime() {
        return dateActivity;
    }

    public void setResponseTime(Double responseTime) {
        this.dateActivity = responseTime;
    }

    public Double getSleep() {
        return sleep;
    }

    public void setSleep(Double sleep) {
        this.sleep = sleep;
    }

    public Double getSocialMediaUsage() {
        return socialMediaUsage;
    }

    public void setSocialMediaUsage(Double socialMediaUsage) {
        this.socialMediaUsage = socialMediaUsage;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Double getDateActivity() {
        return dateActivity;
    }

    public void setDateActivity(Double dateActivity) {
        this.dateActivity = dateActivity;
    }


    public Double getTotal() {
        return total;
    }

    public void setTotal(Double total) {
        this.total = total;
    }
}
