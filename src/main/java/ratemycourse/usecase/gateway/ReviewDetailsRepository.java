package ratemycourse.usecase.gateway;

import java.util.List;
import ratemycourse.entity.ReviewDetails;

/** Returns one course's submissions in storage order, oldest first. */
public interface ReviewDetailsRepository {
    List<ReviewDetails> detailsFor(String code) throws DataAccessException;
}
