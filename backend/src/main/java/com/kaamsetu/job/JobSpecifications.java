package com.kaamsetu.job;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Dynamic JPA specifications for searching open jobs.
public final class JobSpecifications {

    private JobSpecifications() {
    }

    // Build a specification matching OPEN, non-past jobs with optional filters.
    public static Specification<Job> openJobs(
            JobCategory category,
            String district,
            String taluka,
            LocalDate dateFrom,
            Integer minWage,
            String q) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), JobStatus.OPEN));
            predicates.add(cb.greaterThanOrEqualTo(root.get("jobDate"), LocalDate.now()));

            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (hasText(district)) {
                predicates.add(cb.equal(cb.lower(root.get("district")), district.trim().toLowerCase(Locale.ROOT)));
            }
            if (hasText(taluka)) {
                predicates.add(cb.equal(cb.lower(root.get("taluka")), taluka.trim().toLowerCase(Locale.ROOT)));
            }
            if (dateFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("jobDate"), dateFrom));
            }
            if (minWage != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("wage"), minWage));
            }
            if (hasText(q)) {
                String pattern = "%" + escapeLike(q.trim().toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.get("description")), pattern, '\\')
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
