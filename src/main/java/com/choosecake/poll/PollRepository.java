package com.choosecake.poll;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PollRepository extends JpaRepository<Poll, Long> {

    Optional<Poll> findByCode(String code);

    boolean existsByCode(String code);
}
