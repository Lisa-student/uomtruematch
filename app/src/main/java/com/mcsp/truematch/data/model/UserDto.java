package com.mcsp.truematch.data.model;

import java.util.ArrayList;
import java.util.Date;

public class UserDto {

    private String userID;
    private String email;
    private String firstName;
    private String lastName;
    private Date birthDate;
    private String gender;
    private String profilePictureBase64;
    private ArrayList<String> languages;
    private String biography;

    public UserDto() {}

    public UserDto(String userID, String email, String firstName, String lastName, String gender, String biography, ArrayList<String> languages, Date birthDate, String profilePictureBase64) {
        this.userID = userID;
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.gender = gender;
        this.biography = biography;
        this.languages = languages;
        this.birthDate = birthDate;
        this.profilePictureBase64 = profilePictureBase64;
    }

    public String getUserID() { return userID; }
    public void setUserID(String userID) { this.userID = userID; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getBiography() { return biography; }
    public void setBiography(String biography) { this.biography = biography; }

    public ArrayList<String> getLanguages() { return languages; }
    public void setLanguages(ArrayList<String> languages) { this.languages = languages; }

    public Date getBirthDate() { return birthDate; }
    public void setBirthDate(Date birthDate) { this.birthDate = birthDate; }

    public String getProfilePictureBase64() {
        return profilePictureBase64;
    }

    public void setProfilePictureBase64(String profilePictureBase64) {
        this.profilePictureBase64 = profilePictureBase64;
    }


}
