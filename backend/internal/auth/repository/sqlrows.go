package repository

const (
	CreateMagicLink  = `INSERT INTO magic_links (email, token, expires_at) VALUES ($1, $2, $3)`
	ConsumeMagicLink = `
		UPDATE magic_links
		SET used = TRUE, used_at = CURRENT_TIMESTAMP
		WHERE token = $1 AND used = FALSE AND expires_at > CURRENT_TIMESTAMP
		RETURNING email`
	ApproveUserVerification = `
		INSERT INTO users (email, email_verified)
		VALUES ($1, TRUE)
		ON CONFLICT (email) DO UPDATE SET email_verified = TRUE
		RETURNING user_id
	`
	GetUser = `
		SELECT u.user_id, u.email, u.email_verified, u.name, u.role_id,
		       u.role_display_name, u.family_group_id, u.created_at, r.code
		FROM users u
		JOIN roles r ON r.role_id = u.role_id
		WHERE u.user_id = $1
	`
)
