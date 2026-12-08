DELETE FROM points_transactions
WHERE type = 'bank_deposit';

ALTER TABLE points_transactions
DROP CONSTRAINT IF EXISTS points_transactions_type_check;

ALTER TABLE points_transactions
ADD CONSTRAINT points_transactions_type_check
CHECK (type IN ('accrual'));

DROP TABLE IF EXISTS banks;

ALTER TABLE tasks
DROP COLUMN IF EXISTS period_id;

DROP TABLE IF EXISTS periods;

ALTER TABLE settings
DROP COLUMN IF EXISTS period_type,
DROP COLUMN IF EXISTS period_close_day,
DROP COLUMN IF EXISTS points_to_bank_percent,
DROP COLUMN IF EXISTS points_carry_percent;
