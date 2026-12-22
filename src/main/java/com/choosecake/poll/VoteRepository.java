package com.choosecake.poll;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VoteRepository extends JpaRepository<Vote, Long> {
    boolean existsByPollAndVoterToken(Poll poll, String voterToken);

    List<Vote> findByPoll(Poll poll);

    @Modifying
    @Query("DELETE FROM Vote v WHERE v.poll = :poll")
    void deleteByPoll(@Param("poll") Poll poll);
}
