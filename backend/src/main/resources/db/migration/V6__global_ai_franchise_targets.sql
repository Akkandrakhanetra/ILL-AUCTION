CREATE TABLE ai_franchise_priority_targets (
    id BIGSERIAL PRIMARY KEY,
    franchise_id BIGINT NOT NULL REFERENCES franchises(id),
    player_id BIGINT NOT NULL REFERENCES players(id),
    minimum_target_price NUMERIC(10,2) NOT NULL CHECK (minimum_target_price > 0),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_ai_franchise_priority_target UNIQUE (franchise_id, player_id)
);

INSERT INTO ai_franchise_priority_targets
    (franchise_id, player_id, minimum_target_price, is_active)
SELECT rf.franchise_id, t.player_id, t.minimum_target_price, t.is_active
FROM ai_priority_targets t
JOIN room_franchises rf
    ON rf.id = t.room_franchise_id
   AND rf.room_id = t.room_id
JOIN auction_rooms r ON r.id = t.room_id
WHERE r.room_code = 'ILL86QXZJ'
ON CONFLICT (franchise_id, player_id)
DO UPDATE SET
    minimum_target_price = EXCLUDED.minimum_target_price,
    is_active = EXCLUDED.is_active;
