package repository

const (
	LockFamilyForUpdate = `
		SELECT family_group_id
		FROM family_groups
		WHERE family_group_id = $1
		FOR UPDATE
	`

	GetMemberRole = `
		SELECT r.code
		FROM users u
		JOIN roles r ON r.role_id = u.role_id
		WHERE u.user_id = $1 AND u.family_group_id = $2
	`

	FindActivePeriod = `
		SELECT period_id
		FROM periods
		WHERE family_group_id = $1
		  AND status = 'active'
		  AND start_date <= $2::date
		  AND end_date >= $2::date
		ORDER BY start_date DESC, period_id DESC
		LIMIT 1
		FOR UPDATE
	`

	CreateActivePeriod = `
		INSERT INTO periods (family_group_id, start_date, end_date, status)
		VALUES ($1, $2::date, $2::date + 6, 'active')
		RETURNING period_id
	`

	CreateTask = `
		INSERT INTO tasks (
			family_group_id, creator_id, assignee_id, task_name,
			description, points, due_at, period_id
		)
		VALUES ($1, $2, $3, $4, $5, $6, $7, $8)
		RETURNING task_id, family_group_id, creator_id, assignee_id,
		          task_name, description, status, points, due_at,
		          period_id, created_at, updated_at, deleted_at
	`

	GetTask = `
		SELECT task_id, family_group_id, creator_id, assignee_id,
		       task_name, description, status, points, due_at,
		       period_id, created_at, updated_at, deleted_at
		FROM tasks
		WHERE task_id = $1 AND deleted_at IS NULL
	`

	LockTaskForUpdate = GetTask + `
		FOR UPDATE
	`

	ListFamilyTasks = `
		SELECT task_id, family_group_id, creator_id, assignee_id,
		       task_name, description, status, points, due_at,
		       period_id, created_at, updated_at, deleted_at
		FROM tasks
		WHERE family_group_id = $1 AND deleted_at IS NULL
		ORDER BY created_at DESC, task_id DESC
	`

	ListVisibleChildTasks = `
		SELECT task_id, family_group_id, creator_id, assignee_id,
		       task_name, description, status, points, due_at,
		       period_id, created_at, updated_at, deleted_at
		FROM tasks
		WHERE family_group_id = $1
		  AND deleted_at IS NULL
		  AND (assignee_id = $2 OR (assignee_id IS NULL AND status = 'todo'))
		ORDER BY created_at DESC, task_id DESC
	`

	UpdateTask = `
		UPDATE tasks
		SET task_name = COALESCE($2, task_name),
		    description = CASE WHEN $3 THEN $4 ELSE description END,
		    assignee_id = CASE WHEN $5 THEN $6 ELSE assignee_id END,
		    points = COALESCE($7, points),
		    due_at = CASE WHEN $8 THEN $9 ELSE due_at END,
		    updated_at = $10
		WHERE task_id = $1 AND deleted_at IS NULL
		RETURNING task_id, family_group_id, creator_id, assignee_id,
		          task_name, description, status, points, due_at,
		          period_id, created_at, updated_at, deleted_at
	`

	SoftDeleteTask = `
		UPDATE tasks
		SET deleted_at = $2, updated_at = $2
		WHERE task_id = $1 AND deleted_at IS NULL
	`

	DoTask = `
		UPDATE tasks
		SET assignee_id = $2,
		    status = 'in_progress',
		    updated_at = $3
		WHERE task_id = $1 AND deleted_at IS NULL
		RETURNING task_id, family_group_id, creator_id, assignee_id,
		          task_name, description, status, points, due_at,
		          period_id, created_at, updated_at, deleted_at
	`

	CompleteTask = `
		UPDATE tasks
		SET status = 'pending_approve', updated_at = $2
		WHERE task_id = $1 AND deleted_at IS NULL
		RETURNING task_id, family_group_id, creator_id, assignee_id,
		          task_name, description, status, points, due_at,
		          period_id, created_at, updated_at, deleted_at
	`

	ApproveTask = `
		UPDATE tasks
		SET status = 'done', updated_at = $2
		WHERE task_id = $1 AND deleted_at IS NULL
		RETURNING task_id, family_group_id, creator_id, assignee_id,
		          task_name, description, status, points, due_at,
		          period_id, created_at, updated_at, deleted_at
	`

	RejectTask = `
		UPDATE tasks
		SET status = 'in_progress', updated_at = $2
		WHERE task_id = $1 AND deleted_at IS NULL
		RETURNING task_id, family_group_id, creator_id, assignee_id,
		          task_name, description, status, points, due_at,
		          period_id, created_at, updated_at, deleted_at
	`

	InsertPointsTransaction = `
		INSERT INTO points_transactions (family_group_id, user_id, task_id, amount, type)
		VALUES ($1, $2, $3, $4, $5)
	`

	EnsureBank = `
		INSERT INTO banks (family_group_id, balance)
		VALUES ($1, 0)
		ON CONFLICT (family_group_id) DO NOTHING
	`

	AddBankBalance = `
		UPDATE banks
		SET balance = balance + $2
		WHERE family_group_id = $1
	`
)
