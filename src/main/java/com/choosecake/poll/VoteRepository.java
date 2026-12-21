package com.choosecake.poll;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VoteRepository extends JpaRepository<Vote, Long> {

    boolean existsByPollAndVoterToken(Poll poll, String voterToken);

    List<Vote> findByPoll(Poll poll);
}
