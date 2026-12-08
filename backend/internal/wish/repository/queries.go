package repository

const (
	GetMemberRole = `
		SELECT r.code
		FROM users u
		JOIN roles r ON r.role_id = u.role_id
		WHERE u.user_id = $1 AND u.family_group_id = $2
	`

	CreateWish = `
		INSERT INTO wishes (family_group_id, created_by, title, description, price, status)
		VALUES ($1, $2, $3, $4, $5, 'pending')
		RETURNING wish_id, family_group_id, created_by, title, description,
		          price, status, approved_by, created_at, purchased_at, fulfilled_at
	`

	ListFamilyWishes = `
		SELECT wish_id, family_group_id, created_by, title, description,
		       price, status, approved_by, created_at, purchased_at, fulfilled_at
		FROM wishes
		WHERE family_group_id = $1
		ORDER BY created_at DESC, wish_id DESC
	`

	ListChildWishes = `
		SELECT wish_id, family_group_id, created_by, title, description,
		       price, status, approved_by, created_at, purchased_at, fulfilled_at
		FROM wishes
		WHERE family_group_id = $1 AND created_by = $2
		ORDER BY created_at DESC, wish_id DESC
	`

	LockWishForUpdate = `
		SELECT wish_id, family_group_id, created_by, title, description,
		       price, status, approved_by, created_at, purchased_at, fulfilled_at
		FROM wishes
		WHERE wish_id = $1
		FOR UPDATE
	`

	ApproveWish = `
		UPDATE wishes
		SET status = 'approved', approved_by = $2
		WHERE wish_id = $1
		RETURNING wish_id, family_group_id, created_by, title, description,
		          price, status, approved_by, created_at, purchased_at, fulfilled_at
	`

	RejectWish = `
		UPDATE wishes
		SET status = 'rejected'
		WHERE wish_id = $1
		RETURNING wish_id, family_group_id, created_by, title, description,
		          price, status, approved_by, created_at, purchased_at, fulfilled_at
	`

	UpdateWish = `
		UPDATE wishes
		SET title = COALESCE($2, title),
		    description = CASE WHEN $3 THEN $4 ELSE description END,
		    price = COALESCE($5, price)
		WHERE wish_id = $1
		RETURNING wish_id, family_group_id, created_by, title, description,
		          price, status, approved_by, created_at, purchased_at, fulfilled_at
	`

	DeleteWish = `
		DELETE FROM wishes
		WHERE wish_id = $1
	`

	LockUserForUpdate = `
		SELECT user_id
		FROM users
		WHERE user_id = $1
		FOR UPDATE
	`

	GetUserBalance = `
		SELECT (
			SELECT COALESCE(SUM(amount), 0)
			FROM points_transactions
			WHERE user_id = $1 AND type = 'accrual'
		) - (
			SELECT COALESCE(SUM(amount), 0)
			FROM wish_purchases
			WHERE user_id = $1
		)
	`

	InsertPurchase = `
		INSERT INTO wish_purchases (family_group_id, wish_id, user_id, amount)
		VALUES ($1, $2, $3, $4)
	`

	MarkWishPurchased = `
		UPDATE wishes
		SET status = 'purchased', purchased_at = $2
		WHERE wish_id = $1
		RETURNING wish_id, family_group_id, created_by, title, description,
		          price, status, approved_by, created_at, purchased_at, fulfilled_at
	`

	FulfillWish = `
		UPDATE wishes
		SET status = 'fulfilled', fulfilled_at = $2
		WHERE wish_id = $1
		RETURNING wish_id, family_group_id, created_by, title, description,
		          price, status, approved_by, created_at, purchased_at, fulfilled_at
	`
)
