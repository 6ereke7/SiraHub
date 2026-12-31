package com.sirahub.model;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** A link on a professional profile, for example a portfolio. Only http and https are stored. */
public class ProfileLink {

    private int linkId;
    private int userId;
    private LinkType type;
    private String url;

    public int getLinkId() {
        return linkId;
    }

    public void setLinkId(int linkId) {
        this.linkId = linkId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public LinkType getType() {
        return type;
    }

    public void setType(LinkType type) {
        this.type = type;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    /** The address without "https://" and "www.", for showing it. */
    public String getShortUrl() {
        String text = url.replaceFirst("(?i)^https?://", "").replaceFirst("(?i)^www\\.", "");
        return text.endsWith("/") ? text.substring(0, text.length() - 1) : text;
    }

    /** The name of the site, for example "github.com". */
    public String getHost() {
        try {
            String host = new URI(url).getHost();
            return host == null ? "" : host.toLowerCase(Locale.ROOT).replaceFirst("^www\\.", "");
        } catch (URISyntaxException e) {
            return "";
        }
    }
}
