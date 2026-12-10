package com.kaamsetu.user;

import org.springframework.stereotype.Component;

// Temporary stub returning zero ratings until the reviews module is implemented.
@Component
public class DefaultRatingProvider implements RatingProvider {

    @Override
    public RatingSummary getRatingForUser(Long userId) {
        return new RatingSummary(0.0, 0L);
    }
}
