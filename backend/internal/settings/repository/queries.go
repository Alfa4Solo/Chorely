package repository

const (
	GetMemberRole = `
		SELECT r.code
		FROM users u
		JOIN roles r ON r.role_id = u.role_id
		WHERE u.user_id = $1 AND u.family_group_id = $2
	`

	EnsureSettings = `
		INSERT INTO settings (family_group_id, require_approval)
		VALUES ($1, TRUE)
		ON CONFLICT (family_group_id) DO NOTHING
	`

	GetSettings = `
		SELECT family_group_id, require_approval
		FROM settings
		WHERE family_group_id = $1
	`

	UpdateSettings = `
		INSERT INTO settings (family_group_id, require_approval)
		VALUES ($1, $2)
		ON CONFLICT (family_group_id)
		DO UPDATE SET require_approval = EXCLUDED.require_approval
		RETURNING family_group_id, require_approval
	`
)
