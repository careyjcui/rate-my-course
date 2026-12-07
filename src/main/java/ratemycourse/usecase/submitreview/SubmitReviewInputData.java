package ratemycourse.usecase.submitreview;

/** A student's ratings and optional course context for one submission. */
public final class SubmitReviewInputData {
    public final String courseCode;
    public final String term;
    public final int enjoyment;
    public final int difficulty;
    public final int workload;
    public final String comment;
    public final String profileId;

    public SubmitReviewInputData(String courseCode, String term, int enjoyment, int difficulty, int workload,
            String comment) {
        this(courseCode, term, enjoyment, difficulty, workload, comment, null);
    }

    public SubmitReviewInputData(String courseCode, String term, int enjoyment, int difficulty, int workload,
            String comment, String profileId) {
        this.courseCode = courseCode;
        this.term = term;
        this.enjoyment = enjoyment;
        this.difficulty = difficulty;
        this.workload = workload;
        this.comment = comment;
        this.profileId = profileId;
    }
}
