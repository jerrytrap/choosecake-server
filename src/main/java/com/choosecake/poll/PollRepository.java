package com.choosecake.poll;

import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PollRepository extends JpaRepository<Poll, Long> {
    @EntityGraph(attributePaths = "options")
    Optional<Poll> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByAdminToken(String adminToken);

    @EntityGraph(attributePaths = "options")
    Optional<Poll> findByAdminToken(String adminToken);

    @Modifying
    @Query("DELETE FROM Poll p WHERE p.createdAt < :threshold")
    int deleteByCreatedAtBefore(@Param("threshold") LocalDateTime threshold);
}
