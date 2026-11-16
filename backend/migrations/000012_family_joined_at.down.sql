DROP INDEX IF EXISTS users_family_joined_idx;

ALTER TABLE users
DROP CONSTRAINT IF EXISTS users_family_membership_period_chk;

ALTER TABLE users
DROP COLUMN IF EXISTS family_joined_at;
