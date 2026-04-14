package com.entity;

import java.io.File;

public class AppConfig {
    private String steamId;
    private String defaultSavePath;
    private String defaultOpenPath;
    private String proxyHost;
    private int proxyPort;
    private String proxyType;
    
    public AppConfig() {
        this.steamId = "";
        this.defaultSavePath = System.getProperty("user.home") + File.separator + "Desktop";
        this.defaultOpenPath = System.getProperty("user.home") + File.separator + "Desktop";
        this.proxyHost = "";
        this.proxyPort = 0;
        this.proxyType = "HTTP";
    }
    
    public String getSteamId() { return steamId; }
    public void setSteamId(String steamId) { this.steamId = steamId; }
    
    public String getDefaultSavePath() { return defaultSavePath; }
    public void setDefaultSavePath(String defaultSavePath) { this.defaultSavePath = defaultSavePath; }
    
    public String getDefaultOpenPath() { return defaultOpenPath; }
    public void setDefaultOpenPath(String defaultOpenPath) { this.defaultOpenPath = defaultOpenPath; }
    
    public String getProxyHost() { return proxyHost; }
    public void setProxyHost(String proxyHost) { this.proxyHost = proxyHost; }
    
    public int getProxyPort() { return proxyPort; }
    public void setProxyPort(int proxyPort) { this.proxyPort = proxyPort; }
    
    public String getProxyType() { return proxyType; }
    public void setProxyType(String proxyType) { this.proxyType = proxyType; }
}