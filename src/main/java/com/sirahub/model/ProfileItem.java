package com.sirahub.model;

import java.time.LocalDate;
import java.util.List;

/**
 * One row of profile_items: a project, certification, language, honor or
 * influence of a professional profile. What "detail", the dates and the
 * address mean depends on the kind; see db/schema.sql.
 */
public class ProfileItem {

    /** The kinds, with the name used in addresses and text keys. */
    public enum Kind {
        PROJECT("Project", "project"),
        CERTIFICATION("Certification", "certification"),
        LANGUAGE("Language", "language"),
        HONOR("Honor", "honor"),
        INFLUENCE("Influence", "influence");

        private final String column;
        private final String key;

        Kind(String column, String key) {
            this.column = column;
            this.key = key;
        }

        /** The value in the database. */
        public String getColumn() {
            return column;
        }

        /** The name in addresses and text keys, for example "project". */
        public String getKey() {
            return key;
        }

        public static Kind ofColumn(String column) {
            for (Kind kind : values()) {
                if (kind.column.equals(column)) {
                    return kind;
                }
            }
            throw new IllegalArgumentException("Unknown kind: " + column);
        }

        /** The kind with this name, or null. */
        public static Kind ofKey(String key) {
            for (Kind kind : values()) {
                if (kind.key.equals(key)) {
                    return kind;
                }
            }
            return null;
        }
    }

    /** What a language entry may say about the level. */
    public static final List<String> PROFICIENCIES = List.of("Elementary", "Limited", "Professional", "Full", "Native");

    /** What an influence may be. */
    public static final List<String> INFLUENCE_TYPES = List.of("Person", "Book", "Podcast");

    private int itemId;
    private int userId;
    private Kind kind;
    private String title;
    private String detail;
    private LocalDate startDate;
    private LocalDate endDate;
    private String url;
    private String description;

    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public Kind getKind() {
        return kind;
    }

    public void setKind(Kind kind) {
        this.kind = kind;
    }

    /** "project", "certification" and so on, for the page. */
    public String getKindKey() {
        return kind.getKey();
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    /** Issuer, proficiency or the type of influence; or null. */
    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    /** The address without "https://" and "www.", for showing it. */
    public String getShortUrl() {
        if (url == null) {
            return null;
        }
        String text = url.replaceFirst("(?i)^https?://", "").replaceFirst("(?i)^www\\.", "");
        return text.endsWith("/") ? text.substring(0, text.length() - 1) : text;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
