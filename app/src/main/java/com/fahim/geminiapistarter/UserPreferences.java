package com.fahim.geminiapistarter;

import androidx.annotation.NonNull;

public class UserPreferences {

    private String userName;
    private boolean useDarkTheme;
    private String preferredLanguage;
    private boolean enableVoiceInput;
    private int textSize; // 0 = small, 1 = normal, 2 = large

    public UserPreferences() {
        this.userName = "User";
        this.useDarkTheme = false;
        this.preferredLanguage = "en"; // default: English
        this.enableVoiceInput = true;
        this.textSize = 1; // normal
    }

    // --- Getters and Setters ---
    @NonNull
    public String getUserName() {
        return userName != null ? userName : "User";
    }
    public void setUserName(String userName) {
        this.userName = (userName != null && !userName.trim().isEmpty()) ? userName : "User";
    }

    public boolean isUseDarkTheme() {
        return useDarkTheme;
    }
    public void setUseDarkTheme(boolean useDarkTheme) {
        this.useDarkTheme = useDarkTheme;
    }

    @NonNull
    public String getPreferredLanguage() {
        return preferredLanguage != null ? preferredLanguage : "en";
    }
    public void setPreferredLanguage(String preferredLanguage) {
        this.preferredLanguage = (preferredLanguage != null && !preferredLanguage.trim().isEmpty())
                ? preferredLanguage : "en";
    }

    public boolean isEnableVoiceInput() {
        return enableVoiceInput;
    }
    public void setEnableVoiceInput(boolean enableVoiceInput) {
        this.enableVoiceInput = enableVoiceInput;
    }

    public int getTextSize() {
        return textSize;
    }
    public void setTextSize(int textSize) {
        if (textSize < 0 || textSize > 2) {
            this.textSize = 1; // fallback to normal
        } else {
            this.textSize = textSize;
        }
    }

    // --- Utility Methods ---
    @Override
    public String toString() {
        return "UserPreferences{" +
                "userName='" + userName + '\'' +
                ", useDarkTheme=" + useDarkTheme +
                ", preferredLanguage='" + preferredLanguage + '\'' +
                ", enableVoiceInput=" + enableVoiceInput +
                ", textSize=" + textSize +
                '}';
    }
}