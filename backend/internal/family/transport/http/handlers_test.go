package http

import (
	"bytes"
	"context"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"testing"
	"time"

	"chorly/m/internal/auth/token"
	"chorly/m/internal/family"
	familyService "chorly/m/internal/family/service"
	"chorly/m/internal/middleware"
	"chorly/m/internal/models"
)

type fakeRepository struct {
	family *models.Family
	member *models.FamilyMember

	createCall       int
	createInviteCode string
	roleNameCall     int
	roleName         *string
	roleUpdateError  error
	leave            func(userID, familyID, successorID int64, confirmDeletion bool) (bool, error)
	delete           func(userID, familyID int64) error
}

func (r *fakeRepository) CreateFamily(_ context.Context, _ int64, _, inviteCode string, _ time.Time) (*models.Family, *models.FamilyMember, error) {
	r.createCall++
	r.createInviteCode = inviteCode
	return r.family, r.member, nil
}

func (r *fakeRepository) GetFamilyByID(context.Context, int64) (*models.Family, error) {
	return r.family, nil
}

func (r *fakeRepository) GetFamilyMember(context.Context, int64, int64) (*models.FamilyMember, error) {
	return r.member, nil
}

func (r *fakeRepository) GetJoinPreview(context.Context, string) (*models.FamilyJoinPreview, error) {
	return &models.FamilyJoinPreview{}, nil
}

func (r *fakeRepository) JoinFamily(context.Context, int64, string, time.Time) (*models.FamilyMember, error) {
	return r.member, nil
}

func (r *fakeRepository) ListMembers(context.Context, int64) ([]models.FamilyMember, error) {
	return nil, nil
}

func (r *fakeRepository) UpdateMemberRole(context.Context, int64, int64, int64, string) (*models.FamilyMember, error) {
	return r.member, r.roleUpdateError
}

func TestUpdateMemberRoleReportsOwnerConflict(t *testing.T) {
	router := newTestRouter(t, &fakeRepository{roleUpdateError: family.ErrOwnerMustBeParent})
	response := performRequest(t, router, http.MethodPatch, "/api/families/7/members/10/role", `{"role":"child"}`, 1)
	if response.Code != http.StatusConflict {
		t.Fatalf("expected status %d, got %d: %s", http.StatusConflict, response.Code, response.Body)
	}
	var payload struct{ Code string }
	if err := json.Unmarshal(response.Body.Bytes(), &payload); err != nil {
		t.Fatalf("decode conflict: %v", err)
	}
	if payload.Code != "OWNER_MUST_BE_PARENT" {
		t.Fatalf("unexpected conflict code: %q", payload.Code)
	}
}

func (r *fakeRepository) UpdateMemberRoleName(_ context.Context, _, _, _ int64, roleDisplayName *string) (*models.FamilyMember, error) {
	r.roleNameCall++
	r.roleName = roleDisplayName
	return r.member, nil
}

func (r *fakeRepository) UpdateFamilyName(_ context.Context, _, _ int64, name string) (*models.Family, error) {
	if r.family != nil {
		r.family.Name = name
	}
	return r.family, nil
}

func (r *fakeRepository) DeleteFamily(_ context.Context, userID, familyID int64) error {
	return r.delete(userID, familyID)
}

func (r *fakeRepository) LeaveFamily(_ context.Context, userID, familyID, successorID int64, confirmDeletion bool) (bool, error) {
	return r.leave(userID, familyID, successorID, confirmDeletion)
}

func TestLeaveFamilyConfirmationAndSuccessor(t *testing.T) {
	repository := &fakeRepository{
		leave: func(userID, familyID, successorID int64, confirmDeletion bool) (bool, error) {
			if userID != 1 || familyID != 7 {
				t.Fatalf("unexpected user/family: %d/%d", userID, familyID)
			}
			switch {
			case successorID == 9:
				return false, nil
			case successorID != 0:
				return false, family.ErrInvalidSuccessor
			case confirmDeletion:
				return true, nil
			default:
				return false, family.ErrConfirmFamilyDeletion
			}
		},
	}
	router := newTestRouter(t, repository)
	for _, test := range []struct {
		query  string
		status int
	}{
		{"", http.StatusConflict},
		{"?confirmDeletion=true", http.StatusNoContent},
		{"?successorUserId=9", http.StatusNoContent},
		{"?successorUserId=8", http.StatusConflict},
		{"?successorUserId=9&confirmDeletion=true", http.StatusBadRequest},
	} {
		t.Run(test.query, func(t *testing.T) {
			response := performRequest(t, router, http.MethodDelete, "/api/families/7/members/me"+test.query, "", 1)
			if response.Code != test.status {
				t.Fatalf("expected %d, got %d: %s", test.status, response.Code, response.Body)
			}
		})
	}
}

func TestDeleteFamilyRequiresConfirmation(t *testing.T) {
	calls := 0
	router := newTestRouter(t, &fakeRepository{
		delete: func(userID, familyID int64) error {
			calls++
			if userID != 1 || familyID != 7 {
				t.Fatalf("unexpected user/family: %d/%d", userID, familyID)
			}
			return nil
		},
	})
	response := performRequest(t, router, http.MethodDelete, "/api/families/7", "", 1)
	if response.Code != http.StatusConflict || calls != 0 {
		t.Fatalf("unexpected unconfirmed result: %d, calls: %d", response.Code, calls)
	}
	response = performRequest(t, router, http.MethodDelete, "/api/families/7?confirmDeletion=true", "", 1)
	if response.Code != http.StatusNoContent || calls != 1 {
		t.Fatalf("unexpected confirmed result: %d, calls: %d", response.Code, calls)
	}
}

func TestCreateFamilyReturnsInviteCodeToParent(t *testing.T) {
	repository := &fakeRepository{
		family: &models.Family{
			ID:                  7,
			Name:                "Наша семья",
			OwnerUserID:         42,
			InviteCode:          "A1B2C3D4",
			InviteCodeUpdatedAt: time.Date(2026, time.November, 16, 12, 0, 0, 0, time.UTC),
			CreatedAt:           time.Date(2026, time.November, 16, 12, 0, 0, 0, time.UTC),
		},
		member: &models.FamilyMember{
			UserID:         42,
			Email:          "parent@example.com",
			Name:           "Иван",
			Role:           "parent",
			IsOwner:        true,
			FamilyJoinedAt: time.Date(2026, time.November, 16, 12, 0, 0, 0, time.UTC),
		},
	}
	router := newTestRouter(t, repository)

	response := performRequest(t, router, http.MethodPost, "/api/families", `{"name":"Наша семья"}`, 42)
	if response.Code != http.StatusCreated {
		t.Fatalf("expected status %d, got %d: %s", http.StatusCreated, response.Code, response.Body.String())
	}

	var body map[string]any
	if err := json.Unmarshal(response.Body.Bytes(), &body); err != nil {
		t.Fatalf("decode response: %v", err)
	}
	if body["inviteCode"] != "A1B2C3D4" {
		t.Fatalf("expected invite code in response, got %+v", body)
	}
	if repository.createCall != 1 || !validInviteCode(repository.createInviteCode) {
		t.Fatalf("unexpected repository create call: %+v", repository)
	}
}

func TestGetFamilyHidesInviteCodeFromChild(t *testing.T) {
	repository := &fakeRepository{
		family: &models.Family{
			ID:                  7,
			Name:                "Наша семья",
			OwnerUserID:         1,
			InviteCode:          "A1B2C3D4",
			InviteCodeUpdatedAt: time.Date(2026, time.November, 16, 12, 0, 0, 0, time.UTC),
			CreatedAt:           time.Date(2026, time.November, 16, 12, 0, 0, 0, time.UTC),
		},
		member: &models.FamilyMember{
			UserID:         42,
			Email:          "child@example.com",
			Name:           "Аня",
			Role:           "child",
			FamilyJoinedAt: time.Date(2026, time.November, 16, 12, 5, 0, 0, time.UTC),
		},
	}
	router := newTestRouter(t, repository)

	response := performRequest(t, router, http.MethodGet, "/api/families/7", "", 42)
	if response.Code != http.StatusOK {
		t.Fatalf("expected status %d, got %d: %s", http.StatusOK, response.Code, response.Body.String())
	}

	var body map[string]any
	if err := json.Unmarshal(response.Body.Bytes(), &body); err != nil {
		t.Fatalf("decode response: %v", err)
	}
	if _, exists := body["inviteCode"]; exists {
		t.Fatalf("child must not receive invite code: %+v", body)
	}
}

func TestUpdateMemberRoleNameAcceptsNull(t *testing.T) {
	repository := &fakeRepository{
		member: &models.FamilyMember{
			UserID:         10,
			Email:          "member@example.com",
			Name:           "Аня",
			Role:           "child",
			FamilyJoinedAt: time.Date(2026, time.November, 16, 12, 5, 0, 0, time.UTC),
		},
	}
	router := newTestRouter(t, repository)

	response := performRequest(t, router, http.MethodPatch, "/api/families/7/members/10/role-name", `{"roleDisplayName":null}`, 1)
	if response.Code != http.StatusOK {
		t.Fatalf("expected status %d, got %d: %s", http.StatusOK, response.Code, response.Body.String())
	}
	if repository.roleNameCall != 1 || repository.roleName != nil {
		t.Fatalf("unexpected role-name update: %+v", repository)
	}
}

func newTestRouter(t *testing.T, repository *fakeRepository) *http.ServeMux {
	t.Helper()
	service, err := familyService.NewService(repository)
	if err != nil {
		t.Fatalf("create family service: %v", err)
	}
	handler := NewHandler(service, nil)

	secret := []byte("01234567890123456789012345678901")
	mux := http.NewServeMux()
	MapFamilyRoutes(mux, handler, middleware.RequireAuth(secret, func(context.Context, int64) (bool, error) { return true, nil }), false, Subroutes{})
	return mux
}

func performRequest(t *testing.T, handler http.Handler, method, path, body string, userID int64) *httptest.ResponseRecorder {
	t.Helper()

	var requestBody *bytes.Reader
	if body == "" {
		requestBody = bytes.NewReader(nil)
	} else {
		requestBody = bytes.NewReader([]byte(body))
	}
	request := httptest.NewRequest(method, path, requestBody)
	if body != "" {
		request.Header.Set("Content-Type", "application/json")
	}

	accessToken, err := token.SignAccessToken(userID, []byte("01234567890123456789012345678901"), time.Now())
	if err != nil {
		t.Fatalf("sign access token: %v", err)
	}
	request.Header.Set("Authorization", "Bearer "+accessToken)

	recorder := httptest.NewRecorder()
	handler.ServeHTTP(recorder, request)
	return recorder
}

func validInviteCode(code string) bool {
	if len(code) != 8 {
		return false
	}
	for _, char := range code {
		if (char < 'A' || char > 'Z') && (char < '0' || char > '9') {
			return false
		}
	}
	return true
}
