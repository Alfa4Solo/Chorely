package repository

const (
	GetFamilyByID = `
		SELECT family_group_id, name, owner_user_id, invite_code,
		       invite_code_updated_at, created_at
		FROM family_groups
		WHERE family_group_id = $1
	`

	LockFamilyOwnerForUpdate = `
		SELECT family_group_id, owner_user_id
		FROM family_groups
		WHERE family_group_id = $1
		FOR UPDATE
	`

	CreateFamily = `
		INSERT INTO family_groups (name, owner_user_id, invite_code)
		VALUES ($1, $2, $3)
		RETURNING family_group_id, name, owner_user_id, invite_code,
		          invite_code_updated_at, created_at
	`

	GetJoinPreviewByCode = `
		SELECT fg.family_group_id, fg.name, COUNT(u.user_id)::int
		FROM family_groups fg
		LEFT JOIN users u ON u.family_group_id = fg.family_group_id
		WHERE fg.invite_code = $1
		GROUP BY fg.family_group_id, fg.name
	`

	LockUserMembership = `
		SELECT u.family_group_id, r.code
		FROM users u
		JOIN roles r ON r.role_id = u.role_id
		WHERE u.user_id = $1
		FOR UPDATE OF u
	`

	LockFamilyByInviteCode = `
		SELECT family_group_id
		FROM family_groups
		WHERE invite_code = $1
		FOR UPDATE
	`

	SetUserFamilyMembership = `
		UPDATE users
		SET family_group_id = $2,
		    family_joined_at = $3,
		    role_id = (SELECT role_id FROM roles WHERE code = $4)
		WHERE user_id = $1
	`

	ClearUserFamilyMembership = `
		UPDATE users
		SET family_group_id = NULL,
		    family_joined_at = NULL
		WHERE user_id = $1
	`

	GetFamilyMember = `
		SELECT u.user_id, u.email, u.name, r.code, u.role_display_name,
		       (fg.owner_user_id = u.user_id), u.family_joined_at, u.created_at
		FROM users u
		JOIN roles r ON r.role_id = u.role_id
		JOIN family_groups fg ON fg.family_group_id = u.family_group_id
		WHERE u.user_id = $1 AND u.family_group_id = $2
	`

	ListFamilyMembers = `
		SELECT u.user_id, u.email, u.name, r.code, u.role_display_name,
		       (fg.owner_user_id = u.user_id), u.family_joined_at, u.created_at
		FROM users u
		JOIN roles r ON r.role_id = u.role_id
		JOIN family_groups fg ON fg.family_group_id = u.family_group_id
		WHERE u.family_group_id = $1
		ORDER BY u.family_joined_at ASC, u.user_id ASC
	`

	UpdateMemberRole = `
		UPDATE users
		SET role_id = (SELECT role_id FROM roles WHERE code = $3)
		WHERE user_id = $1 AND family_group_id = $2
	`

	UpdateMemberRoleName = `
		UPDATE users
		SET role_display_name = $3
		WHERE user_id = $1 AND family_group_id = $2
	`

	UpdateFamilyName = `
		UPDATE family_groups
		SET name = $2
		WHERE family_group_id = $1
		RETURNING family_group_id, name, owner_user_id, invite_code,
		          invite_code_updated_at, created_at
	`

	CountOtherParents = `
		SELECT COUNT(*)::int
		FROM users u
		JOIN roles r ON r.role_id = u.role_id
		WHERE u.family_group_id = $1
		  AND u.user_id <> $2
		  AND r.code = 'parent'
	`

	LockEligibleSuccessor = `
  SELECT u.user_id
  FROM users u
  JOIN roles r ON r.role_id = u.role_id
  WHERE u.user_id = $1 AND u.family_group_id = $2 AND r.code = 'parent'
  FOR UPDATE OF u
 `
	TransferFamilyOwnership = `
		UPDATE family_groups
		SET owner_user_id = $2
		WHERE family_group_id = $1
	`

	ClearFamilyMembers = `
		UPDATE users
		SET family_group_id = NULL,
		    family_joined_at = NULL
		WHERE family_group_id = $1
	`

	DeletePointsTransactionsByFamily = `
		DELETE FROM points_transactions
		WHERE family_group_id = $1
	`

	DeleteTasksByFamily = `
		DELETE FROM tasks
		WHERE family_group_id = $1
	`

	DeleteWishPurchasesByFamily = `
		DELETE FROM wish_purchases
		WHERE family_group_id = $1
	`

	DeleteWishesByFamily = `
		DELETE FROM wishes
		WHERE family_group_id = $1
	`

	DeleteSettingsByFamily = `
		DELETE FROM settings
		WHERE family_group_id = $1
	`

	DeleteFamily = `
		DELETE FROM family_groups
		WHERE family_group_id = $1
	`
)
