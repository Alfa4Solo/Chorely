UPDATE tasks
SET assignee_id = creator_id
WHERE assignee_id IS NULL;

ALTER TABLE tasks
DROP CONSTRAINT IF EXISTS tasks_unassigned_todo_chk;

ALTER TABLE tasks
ALTER COLUMN assignee_id SET NOT NULL;
