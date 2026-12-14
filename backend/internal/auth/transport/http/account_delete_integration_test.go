package http

import (
	"context"
	"database/sql"
	"encoding/json"
	"errors"
	"fmt"
	"net/http"
	"net/http/httptest"
	"os"
	"path/filepath"
	"strings"
	"testing"
	"time"

	"chorly/m/internal/auth"
	"chorly/m/internal/auth/mailer"
	authRepo "chorly/m/internal/auth/repository"
	authService "chorly/m/internal/auth/service"
	"chorly/m/internal/auth/token"
	"chorly/m/internal/family"
	familyRepo "chorly/m/internal/family/repository"
	"chorly/m/internal/middleware"
	pointsRepo "chorly/m/internal/points/repository"
	taskRepo "chorly/m/internal/task/repository"
	taskService "chorly/m/internal/task/service"
	taskHTTP "chorly/m/internal/task/transport/http"
	wishRepo "chorly/m/internal/wish/repository"
	wishService "chorly/m/internal/wish/service"
	wishHTTP "chorly/m/internal/wish/transport/http"
	_ "github.com/lib/pq"
)

func TestAccountDeletionPostgres(t *testing.T) {
	dsn := os.Getenv("CHORELY_TEST_DATABASE_URL")
	if dsn == "" {
		t.Skip("set CHORELY_TEST_DATABASE_URL to use a test PostgreSQL database")
	}
	db, err := sql.Open("postgres", dsn)
	if err != nil {
		t.Fatal(err)
	}
	defer db.Close()
	db.SetMaxOpenConns(1)
	exec := func(query string, args ...any) {
		t.Helper()
		if _, err := db.Exec(query, args...); err != nil {
			t.Fatalf("%v: %s", err, query)
		}
	}
	readID := func(query string, args ...any) int64 {
		t.Helper()
		var id int64
		if err := db.QueryRow(query, args...).Scan(&id); err != nil {
			t.Fatal(err)
		}
		return id
	}
	schema := fmt.Sprintf("account_deletion_%d", time.Now().UnixNano())
	exec("CREATE SCHEMA " + schema)
	defer func() {
		if _, err := db.Exec("DROP SCHEMA " + schema + " CASCADE"); err != nil {
			t.Error(err)
		}
	}()
	exec("SET search_path TO " + schema)
	migrations, err := filepath.Glob("../../../../migrations/*.up.sql")
	if err != nil || len(migrations) < 17 {
		t.Fatalf("find migrations: %v", err)
	}
	const legacyEmail = "deleted-1@deleted.invalid"
	for _, path := range migrations {
		if strings.HasPrefix(filepath.Base(path), "000017_") {
			exec("INSERT INTO users (user_id, email) VALUES (1,$1)", legacyEmail)
			exec("INSERT INTO users (user_id, email) VALUES (2,'legacy-family-owner@example.test')")
			exec("INSERT INTO family_groups (family_group_id,name,owner_user_id,invite_code) VALUES (1,'legacy',2,'LEGACY12')")
			exec("INSERT INTO tasks (task_id,family_group_id,creator_id,assignee_id,task_name,status) VALUES (1,1,1,1,'legacy task','in_progress')")
			exec("SELECT setval(pg_get_serial_sequence('users','user_id'),2)")
			exec("SELECT setval(pg_get_serial_sequence('family_groups','family_group_id'),1)")
			exec("SELECT setval(pg_get_serial_sequence('tasks','task_id'),1)")
		}
		statements, err := os.ReadFile(path)
		if err != nil {
			t.Fatal(err)
		}
		exec(string(statements))
	}
	if got := readID("SELECT count(*) FROM users WHERE email=$1", legacyEmail); got != 0 {
		t.Fatal("previously anonymized account remained")
	}
	if got := readID("SELECT count(*) FROM tasks WHERE task_id=1 AND creator_id IS NULL AND assignee_id IS NULL AND status='todo'"); got != 1 {
		t.Fatal("previously anonymized account retained a link to its task")
	}

	ctx := context.Background()
	authRepository := authRepo.NewAuthRepository(db)
	families := familyRepo.NewFamilyRepository(db)
	const secret = "01234567890123456789012345678901"
	service, err := authService.NewService(authRepository, mailer.NewLogMailer(nil), "https://example.test/api/auth/verify", secret)
	if err != nil {
		t.Fatal(err)
	}
	router := http.NewServeMux()
	requireAuth := middleware.RequireAuth([]byte(secret), authRepository.UserExists)
	MapAuthRoutes(router, NewHandler(service, nil), requireAuth, false)
	tasksRepository := taskRepo.NewTaskRepository(db)
	tasksService, err := taskService.NewService(tasksRepository)
	if err != nil {
		t.Fatal(err)
	}
	taskHTTP.MapTaskRoutes(router, taskHTTP.NewHandler(tasksService, nil), requireAuth)
	wishesRepository := wishRepo.NewWishRepository(db)
	wishesService, err := wishService.NewService(wishesRepository)
	if err != nil {
		t.Fatal(err)
	}
	wishHTTP.MapWishRoutes(router, wishHTTP.NewHandler(wishesService, nil), requireAuth)
	router.Handle("GET /protected", requireAuth(http.HandlerFunc(func(w http.ResponseWriter, _ *http.Request) {
		w.WriteHeader(http.StatusNoContent)
	})))
	access := func(userID int64) string {
		t.Helper()
		jwt, err := token.SignAccessToken(userID, []byte(secret), time.Now())
		if err != nil {
			t.Fatal(err)
		}
		return jwt
	}
	request := func(method, path, jwt string, status int, code string) []byte {
		t.Helper()
		req := httptest.NewRequest(method, path, nil)
		req.Header.Set("Authorization", "Bearer "+jwt)
		response := httptest.NewRecorder()
		router.ServeHTTP(response, req)
		if response.Code != status || code != "" && !strings.Contains(response.Body.String(), code) {
			t.Fatalf("%s %s: got %d %q, want %d %s", method, path, response.Code, response.Body, status, code)
		}
		return response.Body.Bytes()
	}

	owner := readID("INSERT INTO users (email, email_verified) VALUES ('owner@example.test', true) RETURNING user_id")
	successor := readID("INSERT INTO users (email) VALUES ('successor@example.test') RETURNING user_id")
	child := readID("INSERT INTO users (email) VALUES ('child@example.test') RETURNING user_id")
	group, _, err := families.CreateFamily(ctx, owner, "Test family", "TEST1234", time.Now())
	if err != nil {
		t.Fatal(err)
	}
	for _, userID := range []int64{successor, child} {
		if _, err := families.JoinFamily(ctx, userID, group.InviteCode, time.Now()); err != nil {
			t.Fatal(err)
		}
	}
	if _, err := families.UpdateMemberRole(ctx, owner, group.ID, successor, "parent"); err != nil {
		t.Fatal(err)
	}

	for _, userID := range []int64{successor, child} {
		if _, err := families.UpdateFamilyName(ctx, userID, group.ID, "Forbidden"); !errors.Is(err, family.ErrForbidden) {
			t.Fatalf("rename as non-owner %d: got %v, want forbidden", userID, err)
		}
	}
	if _, err := families.UpdateFamilyName(ctx, owner, group.ID, "Renamed family"); err != nil {
		t.Fatalf("rename as owner: %v", err)
	}
	reloaded, err := families.GetFamilyByID(ctx, group.ID)
	if err != nil || reloaded.Name != "Renamed family" {
		t.Fatalf("reload renamed family: %+v, %v", reloaded, err)
	}

	completed := readID("INSERT INTO tasks (family_group_id,creator_id,assignee_id,task_name,status,points) VALUES ($1,$2,$2,'Done','done',10) RETURNING task_id", group.ID, owner)
	active := readID("INSERT INTO tasks (family_group_id,creator_id,assignee_id,task_name,status) VALUES ($1,$2,$2,'Active','pending_approve') RETURNING task_id", group.ID, owner)
	wish := readID("INSERT INTO wishes (family_group_id,created_by,approved_by,title,status) VALUES ($1,$2,$2,'Wish','purchased') RETURNING wish_id", group.ID, owner)
	exec("INSERT INTO wish_purchases (family_group_id,wish_id,user_id,amount) VALUES ($1,$2,$3,5)", group.ID, wish, owner)
	exec("INSERT INTO points_transactions (family_group_id,user_id,task_id,amount,type) VALUES ($1,$2,$3,10,'accrual')", group.ID, owner, completed)
	now := time.Now()
	refreshHash := strings.Repeat("a", 64)
	if err := authRepository.CreateSession(ctx, owner, refreshHash, now, now.Add(time.Hour)); err != nil {
		t.Fatal(err)
	}
	if err := authRepository.CreateMagicLink(ctx, "owner@example.test", "old-magic-link-hash", now.Add(time.Hour)); err != nil {
		t.Fatal(err)
	}

	ownerJWT := access(owner)
	successorJWT := access(successor)
	childJWT := access(child)
	const endpoint = "/api/auth/me"
	takeover := fmt.Sprintf("%s?successorUserId=%d", endpoint, successor)
	request("GET", "/protected", ownerJWT, 204, "")
	request("DELETE", endpoint, ownerJWT, 409, "FAMILY_OWNER")
	request("DELETE", fmt.Sprintf("%s?successorUserId=%d", endpoint, child), ownerJWT, 409, "INVALID_SUCCESSOR")
	request("DELETE", takeover, childJWT, 409, "FAMILY_CHANGED")
	request("DELETE", endpoint+"?successorUserId=0", ownerJWT, 400, "BAD_REQUEST")

	// Force a late failure after ownership was transferred and links were removed.
	exec("CREATE TABLE qa_blocking_reference (user_id BIGINT REFERENCES users(user_id))")
	exec("INSERT INTO qa_blocking_reference VALUES ($1)", owner)
	request("DELETE", takeover, ownerJWT, 500, "INTERNAL_ERROR")
	if got := readID("SELECT owner_user_id FROM family_groups WHERE family_group_id=$1", group.ID); got != owner {
		t.Fatal("failed transaction changed owner")
	}
	request("GET", "/protected", ownerJWT, 204, "")
	if got := readID("SELECT count(*) FROM magic_links WHERE email='owner@example.test'"); got != 1 {
		t.Fatal("failed transaction removed login link")
	}
	exec("DROP TABLE qa_blocking_reference")

	request("DELETE", takeover, ownerJWT, 204, "")
	request("GET", "/protected", ownerJWT, 401, "UNAUTHORIZED")
	request("DELETE", takeover, ownerJWT, 401, "UNAUTHORIZED")
	request("GET", "/protected", successorJWT, 204, "")
	if got := readID("SELECT owner_user_id FROM family_groups WHERE family_group_id=$1", group.ID); got != successor {
		t.Fatal("wrong new owner")
	}
	if _, err := families.UpdateFamilyName(ctx, owner, group.ID, "Forbidden"); !errors.Is(err, family.ErrForbidden) {
		t.Fatalf("rename as former owner: got %v, want forbidden", err)
	}
	if _, err := families.UpdateFamilyName(ctx, successor, group.ID, "New owner's family"); err != nil {
		t.Fatalf("rename after ownership transfer: %v", err)
	}
	if got := readID("SELECT count(*) FROM users WHERE user_id=$1", owner); got != 0 {
		t.Fatal("account was not removed")
	}
	if got := readID("SELECT count(*) FROM magic_links WHERE email='owner@example.test'"); got != 0 {
		t.Fatal("login link was not removed")
	}
	if got := readID("SELECT count(*) FROM auth_sessions WHERE user_id=$1", owner); got != 0 {
		t.Fatal("auth session was not removed")
	}
	if _, err := authRepository.RotateSession(ctx, refreshHash, strings.Repeat("b", 64), now); !errors.Is(err, auth.ErrInvalidRefreshToken) {
		t.Fatalf("deleted account's refresh token was not rejected: %v", err)
	}

	tasks, err := tasksRepository.ListTasks(ctx, successor, group.ID)
	if err != nil || len(tasks) != 2 {
		t.Fatalf("read preserved tasks: %v %v", tasks, err)
	}
	for _, task := range tasks {
		if task.CreatorID != nil || task.AssigneeID != nil {
			t.Fatalf("task still references deleted account: %+v", task)
		}
		if task.ID == completed && task.Status != "done" || task.ID == active && task.Status != "todo" {
			t.Fatalf("unexpected task status: %+v", task)
		}
	}
	wishes, err := wishesRepository.ListWishes(ctx, successor, group.ID)
	if err != nil || len(wishes) != 1 || wishes[0].CreatedBy != nil || wishes[0].ApprovedBy != nil {
		t.Fatalf("read preserved wish: %v %v", wishes, err)
	}
	for _, response := range []struct {
		endpoint    string
		authorField string
		wantRows    int
	}{
		{"/api/tasks", "creatorId", 2},
		{"/api/wishes", "createdBy", 1},
	} {
		body := request("GET", fmt.Sprintf("%s?family_id=%d", response.endpoint, group.ID), successorJWT, 200, "")
		var rows []map[string]json.RawMessage
		if err := json.Unmarshal(body, &rows); err != nil || len(rows) != response.wantRows {
			t.Fatalf("read %s: %v, %s", response.endpoint, err, body)
		}
		for _, row := range rows {
			if string(row[response.authorField]) != "0" {
				t.Fatalf("%s must expose a numeric zero for a removed author: %s", response.endpoint, row[response.authorField])
			}
		}
	}
	history, err := pointsRepo.NewPointsRepository(db).GetHistory(ctx, successor, group.ID)
	if err != nil || len(history) != 1 || history[0].AssigneeID != nil || history[0].Points != 10 {
		t.Fatalf("read preserved history: %v %v", history, err)
	}
	if got := readID("SELECT amount FROM points_transactions WHERE task_id=$1 AND user_id IS NULL", completed); got != 10 {
		t.Fatal("accrual lost")
	}
	if got := readID("SELECT amount FROM wish_purchases WHERE wish_id=$1 AND user_id IS NULL", wish); got != 5 {
		t.Fatal("purchase lost")
	}
	request("DELETE", endpoint, successorJWT, 409, "FAMILY_OWNER")
	if _, err := families.UpdateMemberRole(ctx, successor, group.ID, child, "parent"); err != nil {
		t.Fatal(err)
	}
	exec("UPDATE users SET role_id=(SELECT role_id FROM roles WHERE code='child') WHERE user_id=$1", successor)
	request("DELETE", endpoint, childJWT, 409, "FAMILY_MUST_HAVE_PARENT")
	if _, err := families.UpdateMemberRole(ctx, child, group.ID, successor, "parent"); err != nil {
		t.Fatal(err)
	}
	request("DELETE", endpoint, childJWT, 204, "")
	request("GET", "/protected", childJWT, 401, "UNAUTHORIZED")
}
