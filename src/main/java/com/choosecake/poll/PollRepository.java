package com.choosecake.poll;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PollRepository extends JpaRepository<Poll, Long> {
    @EntityGraph(attributePaths = "options")
    Optional<Poll> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByAdminToken(String adminToken);

    @EntityGraph(attributePaths = "options")
    Optional<Poll> findByAdminToken(String adminToken);
}
