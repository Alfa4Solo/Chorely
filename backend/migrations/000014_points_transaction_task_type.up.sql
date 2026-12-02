CREATE UNIQUE INDEX points_transactions_task_type_idx
    ON points_transactions (task_id, type);
