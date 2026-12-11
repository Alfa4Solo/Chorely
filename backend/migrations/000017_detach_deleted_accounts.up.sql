ALTER TABLE tasks ALTER COLUMN creator_id DROP NOT NULL;
ALTER TABLE wishes ALTER COLUMN created_by DROP NOT NULL;
ALTER TABLE points_transactions ALTER COLUMN user_id DROP NOT NULL;
ALTER TABLE wish_purchases ALTER COLUMN user_id DROP NOT NULL;

ALTER TABLE tasks
    DROP CONSTRAINT tasks_unassigned_todo_chk,
    ADD CONSTRAINT tasks_unassigned_status_chk
        CHECK (assignee_id IS NOT NULL OR status IN ('todo', 'done') OR deleted_at IS NOT NULL);

ALTER TABLE tasks
    DROP CONSTRAINT tasks_creator_id_fkey,
    ADD CONSTRAINT tasks_creator_id_fkey
        FOREIGN KEY (creator_id) REFERENCES users (user_id) ON DELETE SET NULL;

ALTER TABLE tasks
    DROP CONSTRAINT tasks_assignee_id_fkey,
    ADD CONSTRAINT tasks_assignee_id_fkey
        FOREIGN KEY (assignee_id) REFERENCES users (user_id) ON DELETE SET NULL;

ALTER TABLE wishes
    DROP CONSTRAINT wishes_created_by_fkey,
    ADD CONSTRAINT wishes_created_by_fkey
        FOREIGN KEY (created_by) REFERENCES users (user_id) ON DELETE SET NULL;

ALTER TABLE wishes
    DROP CONSTRAINT wishes_approved_by_fkey,
    ADD CONSTRAINT wishes_approved_by_fkey
        FOREIGN KEY (approved_by) REFERENCES users (user_id) ON DELETE SET NULL;

ALTER TABLE points_transactions
    DROP CONSTRAINT points_transactions_user_id_fkey,
    ADD CONSTRAINT points_transactions_user_id_fkey
        FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE SET NULL;

ALTER TABLE wish_purchases
    DROP CONSTRAINT wish_purchases_user_id_fkey,
    ADD CONSTRAINT wish_purchases_user_id_fkey
        FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE SET NULL;

-- Reclaim unfinished tasks assigned to accounts anonymized by the previous API.
UPDATE tasks
SET status = 'todo', updated_at = CURRENT_TIMESTAMP
WHERE status IN ('in_progress', 'pending_approve')
  AND deleted_at IS NULL
  AND assignee_id IN (
    SELECT user_id FROM users
    WHERE email = 'deleted-' || user_id || '@deleted.invalid'
      AND email_verified = FALSE
      AND name = ''
      AND family_group_id IS NULL
  );

DELETE FROM users
WHERE email = 'deleted-' || user_id || '@deleted.invalid'
    AND email_verified = FALSE
    AND name = ''
    AND family_group_id IS NULL;
