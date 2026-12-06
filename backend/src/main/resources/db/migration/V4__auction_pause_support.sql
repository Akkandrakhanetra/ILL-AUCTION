ALTER TABLE auction_rooms
    ADD COLUMN paused_remaining_seconds INTEGER;

ALTER TABLE auction_rooms
    ADD CONSTRAINT chk_paused_remaining_seconds
    CHECK (
        paused_remaining_seconds IS NULL
        OR paused_remaining_seconds BETWEEN 0 AND bid_timer_seconds
    );
