ALTER TABLE poll_option DROP FOREIGN KEY fk_poll_option_poll;
ALTER TABLE poll_option ADD CONSTRAINT fk_poll_option_poll FOREIGN KEY (poll_id) REFERENCES poll (id) ON DELETE CASCADE;
