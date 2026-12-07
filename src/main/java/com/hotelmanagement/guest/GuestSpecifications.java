package com.hotelmanagement.guest;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/** Free-text search over name, email and phone. */
public final class GuestSpecifications {

    private GuestSpecifications() {
    }

    public static Specification<Guest> matches(String term) {
        String like = "%" + term.toLowerCase() + "%";
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.like(cb.lower(root.get("firstName")), like));
            predicates.add(cb.like(cb.lower(root.get("lastName")), like));
            predicates.add(cb.like(cb.lower(root.get("email")), like));
            predicates.add(cb.like(cb.lower(cb.coalesce(root.get("phone"), "")), like));
            return cb.or(predicates.toArray(Predicate[]::new));
        };
    }
}
