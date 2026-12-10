package com.kaamsetu.user;

// Provides user rating aggregates; Simran's review query will replace the default stub in Week 4.
public interface RatingProvider {

    RatingSummary getRatingForUser(Long userId);

    record RatingSummary(double ratingAvg, long ratingCount) {
    }
}
