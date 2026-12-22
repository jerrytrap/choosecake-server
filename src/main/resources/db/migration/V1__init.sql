CREATE TABLE poll (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(6) NOT NULL,
    title VARCHAR(255) NOT NULL,
    created_at DATETIME NOT NULL,
    admin_token VARCHAR(255) NOT NULL,
    close_at DATETIME NULL,
    closed BOOLEAN NOT NULL,
    CONSTRAINT uk_poll_code UNIQUE (code)
);

CREATE TABLE poll_option (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    poll_id BIGINT NOT NULL,
    content VARCHAR(255) NOT NULL,
    sort_order INT NOT NULL,
    CONSTRAINT fk_poll_option_poll FOREIGN KEY (poll_id) REFERENCES poll (id)
);

CREATE TABLE vote (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    poll_id BIGINT NOT NULL,
    poll_option_id BIGINT NOT NULL,
    voter_token VARCHAR(255) NOT NULL,
    created_at DATETIME NOT NULL,
    CONSTRAINT uk_vote_poll_voter UNIQUE (poll_id, voter_token),
    CONSTRAINT fk_vote_poll FOREIGN KEY (poll_id) REFERENCES poll (id),
    CONSTRAINT fk_vote_poll_option FOREIGN KEY (poll_option_id) REFERENCES poll_option (id)
);
