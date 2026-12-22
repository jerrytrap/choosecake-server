ALTER TABLE vote DROP FOREIGN KEY fk_vote_poll;
ALTER TABLE vote ADD CONSTRAINT fk_vote_poll FOREIGN KEY (poll_id) REFERENCES poll (id) ON DELETE CASCADE;

ALTER TABLE vote DROP FOREIGN KEY fk_vote_poll_option;
ALTER TABLE vote ADD CONSTRAINT fk_vote_poll_option FOREIGN KEY (poll_option_id) REFERENCES poll_option (id) ON DELETE CASCADE;
