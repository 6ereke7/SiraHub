package com.sirahub.model;

import java.io.Serializable;
import java.util.List;

/**
 * The choices of one member on the Settings pages (table user_settings). A
 * member who never changed anything has the defaults. Kept in the session, so
 * every page knows the theme and the language without asking the database.
 */
public class UserSettings implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final List<String> THEMES = List.of("Light", "Dark", "System");
    public static final List<String> LANGUAGES = List.of("en", "am");
    public static final List<String> FEED_ORDERS = List.of("Recent", "Relevant");
    public static final List<String> PROFILE_VISIBILITIES = List.of("Members", "Connections");

    private int userId;
    private String theme = "Light";
    private String language;
    private String emailLanguage;
    private String feedOrder = "Recent";
    private String profileVisibility = "Members";
    private boolean showOnline = true;
    private boolean readReceipts = true;
    private boolean notifyLikes = true;
    private boolean notifyComments = true;
    private boolean notifyReposts = true;
    private boolean notifyMessages = true;
    private boolean notifyNetwork = true;

    public UserSettings() {
    }

    public UserSettings(int userId) {
        this.userId = userId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }

    /** "en", "am", or null: as chosen on each device. */
    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    /** "en", "am", or null: the language of the pages. */
    public String getEmailLanguage() {
        return emailLanguage;
    }

    public void setEmailLanguage(String emailLanguage) {
        this.emailLanguage = emailLanguage;
    }

    public String getFeedOrder() {
        return feedOrder;
    }

    public void setFeedOrder(String feedOrder) {
        this.feedOrder = feedOrder;
    }

    public boolean isRelevantFirst() {
        return "Relevant".equals(feedOrder);
    }

    public String getProfileVisibility() {
        return profileVisibility;
    }

    public void setProfileVisibility(String profileVisibility) {
        this.profileVisibility = profileVisibility;
    }

    public boolean isShowOnline() {
        return showOnline;
    }

    public void setShowOnline(boolean showOnline) {
        this.showOnline = showOnline;
    }

    public boolean isReadReceipts() {
        return readReceipts;
    }

    public void setReadReceipts(boolean readReceipts) {
        this.readReceipts = readReceipts;
    }

    public boolean isNotifyLikes() {
        return notifyLikes;
    }

    public void setNotifyLikes(boolean notifyLikes) {
        this.notifyLikes = notifyLikes;
    }

    public boolean isNotifyComments() {
        return notifyComments;
    }

    public void setNotifyComments(boolean notifyComments) {
        this.notifyComments = notifyComments;
    }

    public boolean isNotifyReposts() {
        return notifyReposts;
    }

    public void setNotifyReposts(boolean notifyReposts) {
        this.notifyReposts = notifyReposts;
    }

    public boolean isNotifyMessages() {
        return notifyMessages;
    }

    public void setNotifyMessages(boolean notifyMessages) {
        this.notifyMessages = notifyMessages;
    }

    public boolean isNotifyNetwork() {
        return notifyNetwork;
    }

    public void setNotifyNetwork(boolean notifyNetwork) {
        this.notifyNetwork = notifyNetwork;
    }
}
