package ratemycourse.entity;

/** One stored review, including historical terms and optional attribution. */
public final class ReviewDetails {
    public final Review ratings;
    public final String term;
    public final String comment;
    public final String profileId;

    public ReviewDetails(Review ratings, String term, String comment, String profileId) {
        this.ratings = ratings;
        this.term = term;
        this.comment = comment == null ? "" : comment;
        this.profileId = profileId;
    }
}
