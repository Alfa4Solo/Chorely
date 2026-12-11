-- Rollback requires restoring affected records from a backup if users have been deleted.
ALTER TABLE tasks ALTER COLUMN creator_id SET NOT NULL;
ALTER TABLE wishes ALTER COLUMN created_by SET NOT NULL;
ALTER TABLE points_transactions ALTER COLUMN user_id SET NOT NULL;
ALTER TABLE wish_purchases ALTER COLUMN user_id SET NOT NULL;

ALTER TABLE tasks
    DROP CONSTRAINT tasks_unassigned_status_chk,
    ADD CONSTRAINT tasks_unassigned_todo_chk
        CHECK (assignee_id IS NOT NULL OR status = 'todo');

ALTER TABLE tasks
    DROP CONSTRAINT tasks_creator_id_fkey,
    ADD CONSTRAINT tasks_creator_id_fkey
        FOREIGN KEY (creator_id) REFERENCES users (user_id);

ALTER TABLE tasks
    DROP CONSTRAINT tasks_assignee_id_fkey,
    ADD CONSTRAINT tasks_assignee_id_fkey
        FOREIGN KEY (assignee_id) REFERENCES users (user_id);

ALTER TABLE wishes
    DROP CONSTRAINT wishes_created_by_fkey,
    ADD CONSTRAINT wishes_created_by_fkey
        FOREIGN KEY (created_by) REFERENCES users (user_id);

ALTER TABLE wishes
    DROP CONSTRAINT wishes_approved_by_fkey,
    ADD CONSTRAINT wishes_approved_by_fkey
        FOREIGN KEY (approved_by) REFERENCES users (user_id);

ALTER TABLE points_transactions
    DROP CONSTRAINT points_transactions_user_id_fkey,
    ADD CONSTRAINT points_transactions_user_id_fkey
        FOREIGN KEY (user_id) REFERENCES users (user_id);

ALTER TABLE wish_purchases
    DROP CONSTRAINT wish_purchases_user_id_fkey,
    ADD CONSTRAINT wish_purchases_user_id_fkey
        FOREIGN KEY (user_id) REFERENCES users (user_id);
