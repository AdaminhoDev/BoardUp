package com.mywebsite.backend.repository;

import com.mywebsite.backend.model.Project;
import com.mywebsite.backend.model.User;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

public class ProjectSpecification {

    public static Specification<Project> ownedBy(User owner) {
        return (root, query, cb) -> cb.equal(root.get("owner"), owner);
    }

    public static Specification<Project> nameOrDescriptionContains(String search) {
        return (root, query, cb) -> {
            String pattern = "%" + search.toLowerCase() + "%";

            Predicate nameLike = cb.like(cb.lower(root.get("name")), pattern);

            // coalesce to empty string so the LIKE does not fail on null descriptions
            Predicate descLike = cb.like(
                    cb.lower(cb.coalesce(root.<String>get("description"), "")),
                    pattern
            );

            return cb.or(nameLike, descLike);
        };
    }
}
