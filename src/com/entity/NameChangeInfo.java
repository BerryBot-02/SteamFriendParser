package com.entity;

public class NameChangeInfo {
    private String steamId;
    private String oldName;
    private String newName;
    
    public NameChangeInfo(String steamId, String oldName, String newName) {
        this.steamId = steamId;
        this.oldName = oldName;
        this.newName = newName;
    }
    
    public String getSteamId() { return steamId; }
    public String getOldName() { return oldName; }
    public String getNewName() { return newName; }
}