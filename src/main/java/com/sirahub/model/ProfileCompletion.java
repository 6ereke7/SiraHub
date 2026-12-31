package com.sirahub.model;

import java.util.ArrayList;
import java.util.List;

/**
 * How complete a professional profile is: ten parts, ten percent each. It is
 * worked out every time from the saved profile, so it is never out of date.
 */
public class ProfileCompletion {

    /** One part of the profile and the page where the owner adds it. */
    public static final class Part {

        private final String key;
        private final String path;
        private final boolean done;

        Part(String key, String path, boolean done) {
            this.key = key;
            this.path = path;
            this.done = done;
        }

        /** The text key, for example "photo". */
        public String getKey() {
            return key;
        }

        public String getPath() {
            return path;
        }

        public boolean isDone() {
            return done;
        }
    }

    private static final int HIGHLIGHTS = 4;

    private final List<Part> parts = new ArrayList<>();

    public ProfileCompletion(MemberProfile member) {
        SeekerProfile profile = member.getProfile();
        add("photo", "/seeker/me/photo", profile.getPhotoFile() != null);
        add("headline", "/seeker/me/about", profile.getHeadline() != null);
        add("about", "/seeker/me/about", profile.getAbout() != null);
        add("location", "/seeker/me/about", profile.getLocation() != null);
        add("phone", "/seeker/profile", profile.getPhone() != null && !profile.getPhone().isBlank());
        add("experience", "/seeker/me/experience", !member.getExperience().isEmpty());
        add("education", "/seeker/me/education", !member.getEducation().isEmpty());
        add("skills", "/seeker/profile#skills", !member.getSkills().isEmpty());
        add("links", "/seeker/me/link", !member.getLinks().isEmpty());
        add("cv", "/seeker/profile#cv-section", profile.getCvFile() != null);
    }

    private void add(String key, String path, boolean done) {
        parts.add(new Part(key, path, done));
    }

    public List<Part> getParts() {
        return List.copyOf(parts);
    }

    public List<Part> getMissing() {
        return parts.stream().filter(part -> !part.isDone()).toList();
    }

    /**
     * Four parts for the short list on the dashboard: the missing ones first
     * chosen, filled up with finished ones, in the usual order.
     */
    public List<Part> getHighlights() {
        List<Part> chosen = new ArrayList<>(getMissing().stream().limit(HIGHLIGHTS).toList());
        for (Part part : parts) {
            if (chosen.size() >= HIGHLIGHTS) {
                break;
            }
            if (part.isDone()) {
                chosen.add(part);
            }
        }
        chosen.sort(java.util.Comparator.comparingInt(parts::indexOf));
        return chosen;
    }

    public int getPercent() {
        return (int) (parts.stream().filter(Part::isDone).count() * 100 / parts.size());
    }
}
