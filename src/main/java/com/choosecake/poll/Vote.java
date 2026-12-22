package com.choosecake.poll;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"poll_id", "voter_token"}))
public class Vote {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "poll_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Poll poll;

    @ManyToOne
    @JoinColumn(name = "poll_option_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private PollOption option;

    @Column(name = "voter_token", nullable = false)
    private String voterToken;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public Vote(Poll poll, PollOption option, String voterToken) {
        this.poll = poll;
        this.option = option;
        this.voterToken = voterToken;
        this.createdAt = LocalDateTime.now();
    }
}
