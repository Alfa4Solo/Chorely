ALTER TABLE users
ADD COLUMN family_joined_at TIMESTAMPTZ;

UPDATE users
SET family_joined_at = created_at
WHERE family_group_id IS NOT NULL;

ALTER TABLE users
ADD CONSTRAINT users_family_membership_period_chk
CHECK (
    (family_group_id IS NULL AND family_joined_at IS NULL)
    OR (family_group_id IS NOT NULL AND family_joined_at IS NOT NULL)
);

CREATE INDEX users_family_joined_idx
    ON users (family_group_id, family_joined_at);
