package com.entity;

import java.util.Objects;

public class FriendInfo {
    private String steamId;
    private String miniProfile;
    private String searchName;
    
    public FriendInfo(String steamId, String miniProfile, String searchName) {
        this.steamId = steamId;
        this.miniProfile = miniProfile;
        this.searchName = searchName;
    }
    
    public String getSteamId() { return steamId; }
    public String getMiniProfile() { return miniProfile; }
    public String getSearchName() { return searchName; }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        FriendInfo that = (FriendInfo) obj;
        return Objects.equals(steamId, that.steamId);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(steamId);
    }
    
    @Override
    public String toString() {
        return String.format("SteamID: %s, MiniProfile: %s, Name: %s", 
                           steamId, miniProfile, searchName);
    }
    
    public String toFileString() {
        return steamId + "|" + miniProfile + "|" + searchName;
    }
    
    public static FriendInfo fromFileString(String line) {
        String[] parts = line.split("\\|", 3);
        if (parts.length == 3) {
            return new FriendInfo(parts[0], parts[1], parts[2]);
        }
        return null;
    }
}