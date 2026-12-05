DROP TABLE IF EXISTS wish_purchases;

UPDATE wishes
SET status = 'rewarded'
WHERE status = 'fulfilled';

UPDATE wishes
SET status = 'approved'
WHERE status = 'purchased';

ALTER TABLE wishes
DROP CONSTRAINT IF EXISTS wishes_status_check;

ALTER TABLE wishes
ADD CONSTRAINT wishes_status_check
CHECK (status IN ('pending', 'approved', 'rejected', 'rewarded'));

ALTER TABLE wishes
DROP COLUMN IF EXISTS fulfilled_at,
DROP COLUMN IF EXISTS purchased_at,
DROP COLUMN IF EXISTS price;
