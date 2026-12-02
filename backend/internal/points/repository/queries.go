package repository

const (
	GetMemberRole = `
		SELECT r.code
		FROM users u
		JOIN roles r ON r.role_id = u.role_id
		WHERE u.user_id = $1 AND u.family_group_id = $2
	`

	GetBankBalance = `
		SELECT balance
		FROM banks
		WHERE family_group_id = $1
	`

	RatingEntries = `
		WITH active_period AS (
			SELECT period_id
			FROM periods
			WHERE family_group_id = $1
			  AND status = 'active'
			ORDER BY CASE WHEN CURRENT_DATE BETWEEN start_date AND end_date THEN 0 ELSE 1 END,
			         start_date DESC,
			         period_id DESC
			LIMIT 1
		)
		SELECT u.user_id, u.name, u.role_display_name,
		       COALESCE(SUM(CASE
		           WHEN pt.type = 'accrual' AND t.period_id = ap.period_id THEN pt.amount
		           ELSE 0
		       END), 0)::int AS points
		FROM users u
		LEFT JOIN active_period ap ON TRUE
		LEFT JOIN tasks t
		       ON t.family_group_id = u.family_group_id
		      AND t.assignee_id = u.user_id
		LEFT JOIN points_transactions pt
		       ON pt.task_id = t.task_id
		      AND pt.user_id = u.user_id
		WHERE u.family_group_id = $1
		GROUP BY u.user_id, u.name, u.role_display_name
		ORDER BY points DESC, u.name ASC, u.user_id ASC
	`

	ListFamilyHistory = `
		SELECT task_id, task_name, assignee_id, points, updated_at
		FROM tasks
		WHERE family_group_id = $1
		  AND status = 'done'
		  AND deleted_at IS NULL
		ORDER BY updated_at DESC, task_id DESC
	`

	ListMemberHistory = `
		SELECT task_id, task_name, assignee_id, points, updated_at
		FROM tasks
		WHERE family_group_id = $1
		  AND assignee_id = $2
		  AND status = 'done'
		  AND deleted_at IS NULL
		ORDER BY updated_at DESC, task_id DESC
	`
)
