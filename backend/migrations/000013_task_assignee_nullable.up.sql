ALTER TABLE tasks
ALTER COLUMN assignee_id DROP NOT NULL;

ALTER TABLE tasks
ADD CONSTRAINT tasks_unassigned_todo_chk
CHECK (assignee_id IS NOT NULL OR status = 'todo');
