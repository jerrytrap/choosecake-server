package com.choosecake.poll;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Poll {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 6)
    private String code;

    @Column(nullable = false)
    private String title;

    @OneToMany(mappedBy = "poll", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    private List<PollOption> options = new ArrayList<>();

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false, unique = true)
    private String adminToken;

    private LocalDateTime closeAt;

    @Getter(AccessLevel.NONE)
    @Column(nullable = false)
    private boolean closed;

    public Poll(String code, String title, String adminToken, LocalDateTime closeAt) {
        this.code = code;
        this.title = title;
        this.adminToken = adminToken;
        this.closeAt = closeAt;
        this.createdAt = LocalDateTime.now();
    }

    public void addOption(String content, int sortOrder) {
        options.add(new PollOption(this, content, sortOrder));
    }

    public boolean isClosed() {
        return closed || (closeAt != null && closeAt.isBefore(LocalDateTime.now()));
    }

    public void close() {
        this.closed = true;
    }
}
