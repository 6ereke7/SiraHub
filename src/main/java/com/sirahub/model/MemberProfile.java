package com.sirahub.model;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Everything a professional profile page shows about one Job Seeker, and what
 * the reader may see of it. Email, phone and CV are only for the owner and
 * for companies the person applied to.
 */
public class MemberProfile {

    private static final int MAX_SKILLS = 60;

    private SeekerProfile profile;
    private List<ProfileExperience> experience = List.of();
    private List<ProfileEducation> education = List.of();
    private List<ProfileLink> links = List.of();
    private List<ProfileItem> items = List.of();
    private boolean owner;
    private boolean contactVisible;
    private boolean openVisible;
    private boolean preview;
    private boolean limited;
    private int connections;
    private PostPage posts;
    private List<FollowedCompany> following = List.of();
    private int followingCount;
    private List<FollowedCompany> companiesToFollow = List.of();
    private ProfileStats stats;

    public SeekerProfile getProfile() {
        return profile;
    }

    public void setProfile(SeekerProfile profile) {
        this.profile = profile;
    }

    public int getUserId() {
        return profile.getUserId();
    }

    public List<ProfileExperience> getExperience() {
        return experience;
    }

    public void setExperience(List<ProfileExperience> experience) {
        this.experience = List.copyOf(experience);
    }

    public List<ProfileEducation> getEducation() {
        return education;
    }

    public void setEducation(List<ProfileEducation> education) {
        this.education = List.copyOf(education);
    }

    public List<ProfileLink> getLinks() {
        return links;
    }

    public void setLinks(List<ProfileLink> links) {
        this.links = List.copyOf(links);
    }

    /** True if the reader is this Job Seeker. */
    /** The member shares the whole profile only with connections, and the reader is not one. */
    public boolean isLimited() {
        return limited;
    }

    public void setLimited(boolean limited) {
        this.limited = limited;
    }

    public boolean isOwner() {
        return owner;
    }

    public void setOwner(boolean owner) {
        this.owner = owner;
    }

    /** True if the reader may see email and phone: the owner, or a company the person applied to. */
    public boolean isContactVisible() {
        return contactVisible;
    }

    public void setContactVisible(boolean contactVisible) {
        this.contactVisible = contactVisible;
    }

    /** The skills as separate words: the saved text split at commas, semicolons and line breaks. */
    public List<String> getSkills() {
        String text = profile.getSkills();
        if (text == null) {
            return List.of();
        }
        Set<String> seen = new LinkedHashSet<>();
        List<String> skills = new ArrayList<>();
        for (String part : text.split("[,;\\n]+")) {
            String skill = part.strip().replaceAll("\\s+", " ");
            if (!skill.isEmpty() && skills.size() < MAX_SKILLS && seen.add(skill.toLowerCase(Locale.ROOT))) {
                skills.add(skill);
            }
        }
        return skills;
    }

    /** One or two letters for the round picture of a person without a photo. */
    public String getInitials() {
        String[] words = profile.getFullName().strip().split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (int i = 0; i < Math.min(2, words.length); i++) {
            if (!words[i].isEmpty()) {
                initials.appendCodePoint(words[i].codePointAt(0));
            }
        }
        return initials.toString().toUpperCase(Locale.ROOT);
    }

    /** Only for the owner. */
    public ProfileCompletion getCompletion() {
        return owner ? new ProfileCompletion(this) : null;
    }

    public void setItems(List<ProfileItem> items) {
        this.items = List.copyOf(items);
    }

    public List<ProfileItem> getProjects() {
        return of(ProfileItem.Kind.PROJECT);
    }

    public List<ProfileItem> getCertifications() {
        return of(ProfileItem.Kind.CERTIFICATION);
    }

    public List<ProfileItem> getLanguages() {
        return of(ProfileItem.Kind.LANGUAGE);
    }

    public List<ProfileItem> getHonors() {
        return of(ProfileItem.Kind.HONOR);
    }

    public List<ProfileItem> getInfluences() {
        return of(ProfileItem.Kind.INFLUENCE);
    }

    private List<ProfileItem> of(ProfileItem.Kind kind) {
        return items.stream().filter(item -> item.getKind() == kind).toList();
    }

    /**
     * The organization under the headline: where the person works now, or else
     * the school of the latest education entry; null if there is neither.
     */
    public String getCurrentPlace() {
        for (ProfileExperience job : experience) {
            if (job.isCurrent()) {
                return job.getOrganization();
            }
        }
        return education.isEmpty() ? null : education.get(0).getInstitution();
    }

    /** The schools of the education entries, each once, for "Following: Schools". */
    public List<String> getSchools() {
        Set<String> seen = new LinkedHashSet<>();
        List<String> schools = new ArrayList<>();
        for (ProfileEducation school : education) {
            if (seen.add(school.getInstitution().toLowerCase(Locale.ROOT))) {
                schools.add(school.getInstitution());
            }
        }
        return schools;
    }

    /** True if the reader may see "Open to work": see MemberProfileService. */
    public boolean isOpenVisible() {
        return openVisible;
    }

    public void setOpenVisible(boolean openVisible) {
        this.openVisible = openVisible;
    }

    /** True when the owner looks at the profile as other members see it. */
    public boolean isPreview() {
        return preview;
    }

    public void setPreview(boolean preview) {
        this.preview = preview;
    }

    /** Accepted connections of the person. */
    public int getConnections() {
        return connections;
    }

    public void setConnections(int connections) {
        this.connections = connections;
    }

    /** The newest posts of the person that the reader may see, with their total. */
    public PostPage getPosts() {
        return posts;
    }

    public void setPosts(PostPage posts) {
        this.posts = posts;
    }

    public List<FollowedCompany> getFollowing() {
        return following;
    }

    public void setFollowing(List<FollowedCompany> following) {
        this.following = List.copyOf(following);
    }

    public int getFollowingCount() {
        return followingCount;
    }

    public void setFollowingCount(int followingCount) {
        this.followingCount = followingCount;
    }

    /** Only for the owner: active companies with open vacancies they do not follow yet. */
    public List<FollowedCompany> getCompaniesToFollow() {
        return companiesToFollow;
    }

    public void setCompaniesToFollow(List<FollowedCompany> companiesToFollow) {
        this.companiesToFollow = List.copyOf(companiesToFollow);
    }

    /** Only for the owner. */
    public ProfileStats getStats() {
        return stats;
    }

    public void setStats(ProfileStats stats) {
        this.stats = stats;
    }

    /**
     * Only for the owner: what the profile still lacks, as text keys with the
     * address of the form that adds it. Empty when nothing is missing.
     */
    public List<ProfileCompletion.Part> getSuggestions() {
        if (!owner) {
            return List.of();
        }
        List<ProfileCompletion.Part> list = new ArrayList<>();
        if (getProjects().isEmpty()) {
            list.add(new ProfileCompletion.Part("projects", "/seeker/me/item?kind=project", false));
        }
        if (profile.getPhotoFile() == null) {
            list.add(new ProfileCompletion.Part("photo", "/seeker/me/photo", false));
        }
        if (profile.getHeadline() == null) {
            list.add(new ProfileCompletion.Part("headline", "/seeker/me/about", false));
        }
        if (experience.isEmpty()) {
            list.add(new ProfileCompletion.Part("experience", "/seeker/me/experience", false));
        }
        if (getSkills().isEmpty()) {
            list.add(new ProfileCompletion.Part("skills", "/seeker/me/skills", false));
        }
        if (profile.getAbout() == null) {
            list.add(new ProfileCompletion.Part("about", "/seeker/me/about", false));
        }
        if (education.isEmpty()) {
            list.add(new ProfileCompletion.Part("education", "/seeker/me/education", false));
        }
        if (getCertifications().isEmpty()) {
            list.add(new ProfileCompletion.Part("certifications", "/seeker/me/item?kind=certification", false));
        }
        return list;
    }
}
