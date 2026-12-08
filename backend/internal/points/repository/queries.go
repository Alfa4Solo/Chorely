package repository

const (
	GetMemberRole = `
		SELECT r.code
		FROM users u
		JOIN roles r ON r.role_id = u.role_id
		WHERE u.user_id = $1 AND u.family_group_id = $2
	`

	RatingEntries = `
		SELECT u.user_id, u.name, u.role_display_name,
		       COALESCE(a.points, 0) - COALESCE(p.points, 0) AS points
		FROM users u
		LEFT JOIN (
			SELECT user_id, SUM(amount)::int AS points
			FROM points_transactions
			WHERE family_group_id = $1 AND type = 'accrual'
			GROUP BY user_id
		) a ON a.user_id = u.user_id
		LEFT JOIN (
			SELECT user_id, SUM(amount)::int AS points
			FROM wish_purchases
			WHERE family_group_id = $1
			GROUP BY user_id
		) p ON p.user_id = u.user_id
		WHERE u.family_group_id = $1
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
