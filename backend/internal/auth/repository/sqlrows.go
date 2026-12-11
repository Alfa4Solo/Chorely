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
		       u.role_display_name, u.family_group_id, u.family_joined_at,
			       u.created_at, r.code
		FROM users u
		JOIN roles r ON r.role_id = u.role_id
		WHERE u.user_id = $1
	`
	UpdateUserProfile = `
		UPDATE users
		SET name = COALESCE($2, name),
		    role_display_name = CASE WHEN $3 THEN $4 ELSE role_display_name END
		WHERE user_id = $1
		RETURNING user_id
	`
	CreateAuthSession = `
		INSERT INTO auth_sessions (user_id, created_at, expires_at)
		VALUES ($1, $2, $3)
		RETURNING session_id
	`
	CreateRefreshToken = `
		INSERT INTO refresh_tokens (session_id, token_hash, created_at, expires_at)
		VALUES ($1, $2, $3, $4)
	`
	GetRefreshSessionForUpdate = `
		SELECT rt.token_id, rt.session_id, s.user_id,
		       rt.expires_at, rt.used_at, rt.revoked_at,
		       s.expires_at, s.revoked_at
		FROM refresh_tokens rt
		JOIN auth_sessions s ON s.session_id = rt.session_id
		WHERE rt.token_hash = $1
		FOR UPDATE OF rt, s
	`
	MarkRefreshTokenUsed = `
		UPDATE refresh_tokens
		SET used_at = $2
		WHERE token_id = $1
	`
	RevokeAuthSession = `
		UPDATE auth_sessions
		SET revoked_at = $2
		WHERE session_id = $1 AND revoked_at IS NULL
	`
	RevokeSessionByRefreshToken = `
		UPDATE auth_sessions AS s
		SET revoked_at = $2
		FROM refresh_tokens AS rt
		WHERE rt.session_id = s.session_id
		  AND rt.token_hash = $1
		  AND s.revoked_at IS NULL
	`
	GetAccountFamily       = `SELECT family_group_id FROM users WHERE user_id = $1`
	LockAccountForDeletion = `
        SELECT u.email, u.family_group_id, r.code
        FROM users u JOIN roles r ON r.role_id = u.role_id
        WHERE u.user_id = $1
        FOR UPDATE OF u
    `
	AccountExists           = `SELECT EXISTS (SELECT 1 FROM users WHERE user_id = $1)`
	DeleteMagicLinksByEmail = `DELETE FROM magic_links WHERE email = $1`
	ReleaseUnfinishedTasks  = `
        UPDATE tasks
        SET assignee_id = NULL, status = 'todo', updated_at = CURRENT_TIMESTAMP
        WHERE assignee_id = $1
          AND status IN ('in_progress', 'pending_approve')
          AND deleted_at IS NULL
    `
	DeleteAccount = `DELETE FROM users WHERE user_id = $1`
)
