package com.entity;

import java.io.File;

public  class FileInfo {
    public File file1;
    public File file2;
    public boolean wasAdjusted;
    
    public FileInfo(File file1, File file2, boolean wasAdjusted) {
        this.file1 = file1;
        this.file2 = file2;
        this.wasAdjusted = wasAdjusted;
    }
}
