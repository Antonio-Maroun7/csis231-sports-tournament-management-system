-- V3: optimistic locking for matches.
-- Hibernate increments "version" on every update and refuses an update made from an outdated copy
-- (two organizers entering a result for the same match at the same time: the second one gets 409).
ALTER TABLE matches ADD COLUMN version BIGINT NOT NULL DEFAULT 0;