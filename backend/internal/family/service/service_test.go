package service

import (
	"context"
	"errors"
	"strings"
	"testing"
	"time"

	"chorly/m/internal/family"
	"chorly/m/internal/models"
)

type fakeRepository struct {
	family  *models.Family
	member  *models.FamilyMember
	preview *models.FamilyJoinPreview
	members []models.FamilyMember

	createCall       int
	createUserID     int64
	createName       string
	createInviteCode string
	createNow        time.Time

	joinCall       int
	joinUserID     int64
	joinInviteCode string
	joinNow        time.Time

	previewCall int
	previewCode string

	roleCall        int
	roleRequesterID int64
	roleFamilyID    int64
	roleMemberID    int64
	role            string

	roleNameCall        int
	roleNameRequesterID int64
	roleNameFamilyID    int64
	roleNameMemberID    int64
	roleName            *string

	renameCall     int
	renameUserID   int64
	renameFamilyID int64
	renameName     string

	leaveCall      int
	leaveUserID    int64
	leaveFamilyID  int64
	leaveDissolved bool
	err            error
}

func (r *fakeRepository) CreateFamily(_ context.Context, userID int64, name, inviteCode string, now time.Time) (*models.Family, *models.FamilyMember, error) {
	r.createCall++
	r.createUserID = userID
	r.createName = name
	r.createInviteCode = inviteCode
	r.createNow = now
	return r.family, r.member, r.err
}

func (r *fakeRepository) GetFamilyByID(context.Context, int64) (*models.Family, error) {
	return r.family, r.err
}

func (r *fakeRepository) GetFamilyMember(context.Context, int64, int64) (*models.FamilyMember, error) {
	return r.member, r.err
}

func (r *fakeRepository) GetJoinPreview(_ context.Context, code string) (*models.FamilyJoinPreview, error) {
	r.previewCall++
	r.previewCode = code
	return r.preview, r.err
}

func (r *fakeRepository) JoinFamily(_ context.Context, userID int64, inviteCode string, now time.Time) (*models.FamilyMember, error) {
	r.joinCall++
	r.joinUserID = userID
	r.joinInviteCode = inviteCode
	r.joinNow = now
	return r.member, r.err
}

func (r *fakeRepository) UpdateFamilyName(_ context.Context, requesterID, familyGroupID int64, name string) (*models.Family, error) {
	r.renameCall++
	r.renameUserID = requesterID
	r.renameFamilyID = familyGroupID
	r.renameName = name
	return r.family, r.err
}

func (r *fakeRepository) ListMembers(context.Context, int64) ([]models.FamilyMember, error) {
	return r.members, r.err
}

func (r *fakeRepository) UpdateMemberRole(_ context.Context, requesterID, familyGroupID, memberID int64, role string) (*models.FamilyMember, error) {
	r.roleCall++
	r.roleRequesterID = requesterID
	r.roleFamilyID = familyGroupID
	r.roleMemberID = memberID
	r.role = role
	return r.member, r.err
}

func (r *fakeRepository) UpdateMemberRoleName(_ context.Context, requesterID, familyGroupID, memberID int64, roleDisplayName *string) (*models.FamilyMember, error) {
	r.roleNameCall++
	r.roleNameRequesterID = requesterID
	r.roleNameFamilyID = familyGroupID
	r.roleNameMemberID = memberID
	r.roleName = roleDisplayName
	return r.member, r.err
}

func (r *fakeRepository) DeleteFamily(context.Context, int64, int64) error { return nil }

func (r *fakeRepository) LeaveFamily(_ context.Context, userID, familyGroupID int64, _ int64, _ bool) (bool, error) {
	r.leaveCall++
	r.leaveUserID = userID
	r.leaveFamilyID = familyGroupID
	return r.leaveDissolved, r.err
}

func TestCreateFamilyTrimsNameAndGeneratesInviteCode(t *testing.T) {
	repository := &fakeRepository{
		family: &models.Family{ID: 7, Name: "Наша семья"},
		member: &models.FamilyMember{UserID: 42},
	}
	service := newTestService(t, repository)

	familyGroup, member, err := service.CreateFamily(context.Background(), 42, "  Наша семья  ")
	if err != nil {
		t.Fatalf("create family: %v", err)
	}
	if familyGroup.ID != 7 || member.UserID != 42 {
		t.Fatalf("unexpected result: family=%+v member=%+v", familyGroup, member)
	}
	if repository.createCall != 1 || repository.createUserID != 42 {
		t.Fatalf("unexpected create call: %+v", repository)
	}
	if repository.createName != "Наша семья" {
		t.Fatalf("name was not trimmed: %q", repository.createName)
	}
	if !validInviteCode(repository.createInviteCode) {
		t.Fatalf("invalid generated invite code %q", repository.createInviteCode)
	}
	if !repository.createNow.Equal(service.now()) {
		t.Fatalf("unexpected creation time: %s", repository.createNow)
	}
}

func TestCreateFamilyRejectsInvalidName(t *testing.T) {
	invalidNames := []string{
		"",
		"   ",
		strings.Repeat("а", maxFamilyNameLength+1),
	}

	for _, name := range invalidNames {
		repository := &fakeRepository{}
		service := newTestService(t, repository)

		if _, _, err := service.CreateFamily(context.Background(), 42, name); !errors.Is(err, family.ErrInvalidInput) {
			t.Fatalf("name %q: expected ErrInvalidInput, got %v", name, err)
		}
		if repository.createCall != 0 {
			t.Fatalf("repository must not be called for name %q", name)
		}
	}
}

func TestGetJoinPreviewNormalizesInviteCode(t *testing.T) {
	repository := &fakeRepository{
		preview: &models.FamilyJoinPreview{FamilyGroupID: 7, Name: "Наша семья", MemberCount: 3},
	}
	service := newTestService(t, repository)

	preview, err := service.GetJoinPreview(context.Background(), "  a1b2c3d4  ")
	if err != nil {
		t.Fatalf("get join preview: %v", err)
	}
	if preview.FamilyGroupID != 7 {
		t.Fatalf("unexpected preview: %+v", preview)
	}
	if repository.previewCall != 1 || repository.previewCode != "A1B2C3D4" {
		t.Fatalf("invite code was not normalized: %+v", repository)
	}
}

func TestJoinFamilyNormalizesInviteCode(t *testing.T) {
	repository := &fakeRepository{member: &models.FamilyMember{UserID: 42}}
	service := newTestService(t, repository)

	if _, err := service.JoinFamily(context.Background(), 42, "a1b2c3d4"); err != nil {
		t.Fatalf("join family: %v", err)
	}
	if repository.joinCall != 1 || repository.joinUserID != 42 || repository.joinInviteCode != "A1B2C3D4" {
		t.Fatalf("unexpected join call: %+v", repository)
	}
	if !repository.joinNow.Equal(service.now()) {
		t.Fatalf("unexpected join time: %s", repository.joinNow)
	}
}

func TestInviteCodeValidation(t *testing.T) {
	invalidCodes := []string{"", "ABC123", "A1B2C3D4!", "А1Б2В3Г4"}

	for _, code := range invalidCodes {
		repository := &fakeRepository{}
		service := newTestService(t, repository)

		if _, err := service.GetJoinPreview(context.Background(), code); !errors.Is(err, family.ErrInvalidInput) {
			t.Fatalf("preview code %q: expected ErrInvalidInput, got %v", code, err)
		}
		if _, err := service.JoinFamily(context.Background(), 42, code); !errors.Is(err, family.ErrInvalidInput) {
			t.Fatalf("join code %q: expected ErrInvalidInput, got %v", code, err)
		}
		if repository.previewCall != 0 || repository.joinCall != 0 {
			t.Fatalf("repository must not be called for code %q", code)
		}
	}
}

func TestUpdateMemberRoleNormalizesAndValidatesRole(t *testing.T) {
	repository := &fakeRepository{member: &models.FamilyMember{UserID: 10}}
	service := newTestService(t, repository)

	member, err := service.UpdateMemberRole(context.Background(), 1, 7, 10, "  Parent  ")
	if err != nil {
		t.Fatalf("update role: %v", err)
	}
	if member.UserID != 10 || repository.role != "parent" {
		t.Fatalf("unexpected role update: member=%+v repository=%+v", member, repository)
	}

	if _, err := service.UpdateMemberRole(context.Background(), 1, 7, 10, "admin"); !errors.Is(err, family.ErrInvalidInput) {
		t.Fatalf("expected ErrInvalidInput, got %v", err)
	}
	if repository.roleCall != 1 {
		t.Fatalf("repository must not be called for an invalid role: %d calls", repository.roleCall)
	}
}

func TestRenameFamilyTrimsAndValidatesName(t *testing.T) {
	repository := &fakeRepository{family: &models.Family{ID: 7}}
	service := newTestService(t, repository)

	if _, err := service.RenameFamily(context.Background(), 1, 7, "  Семья Ивановых  "); err != nil {
		t.Fatalf("rename family: %v", err)
	}
	if repository.renameName != "Семья Ивановых" {
		t.Fatalf("family name was not trimmed: %q", repository.renameName)
	}
	if repository.renameUserID != 1 || repository.renameFamilyID != 7 {
		t.Fatalf("unexpected rename args: %d/%d", repository.renameUserID, repository.renameFamilyID)
	}

	for _, name := range []string{"", "   ", strings.Repeat("a", maxFamilyNameLength+1)} {
		repository := &fakeRepository{}
		service := newTestService(t, repository)
		if _, err := service.RenameFamily(context.Background(), 1, 7, name); !errors.Is(err, family.ErrInvalidInput) {
			t.Fatalf("expected ErrInvalidInput, got %v", err)
		}
		if repository.renameCall != 0 {
			t.Fatal("repository must not be called for an invalid family name")
		}
	}
}

func TestUpdateMemberRoleNameTrimsAndClearsValue(t *testing.T) {
	repository := &fakeRepository{member: &models.FamilyMember{UserID: 10}}
	service := newTestService(t, repository)

	if _, err := service.UpdateMemberRoleName(context.Background(), 1, 7, 10, stringPointer("  Мама  ")); err != nil {
		t.Fatalf("set role name: %v", err)
	}
	if repository.roleName == nil || *repository.roleName != "Мама" {
		t.Fatalf("role name was not trimmed: %+v", repository.roleName)
	}

	if _, err := service.UpdateMemberRoleName(context.Background(), 1, 7, 10, nil); err != nil {
		t.Fatalf("clear role name: %v", err)
	}
	if repository.roleName != nil {
		t.Fatalf("expected nil role name, got %+v", repository.roleName)
	}
}

func TestUpdateMemberRoleNameRejectsEmptyAndTooLongValue(t *testing.T) {
	invalidNames := []*string{
		stringPointer(""),
		stringPointer("   "),
		stringPointer(strings.Repeat("а", maxRoleDisplayNameLength+1)),
	}

	for _, name := range invalidNames {
		repository := &fakeRepository{}
		service := newTestService(t, repository)

		if _, err := service.UpdateMemberRoleName(context.Background(), 1, 7, 10, name); !errors.Is(err, family.ErrInvalidInput) {
			t.Fatalf("expected ErrInvalidInput, got %v", err)
		}
		if repository.roleNameCall != 0 {
			t.Fatal("repository must not be called for an invalid role name")
		}
	}
}

func TestLeaveFamilyReturnsDissolutionState(t *testing.T) {
	repository := &fakeRepository{leaveDissolved: true}
	service := newTestService(t, repository)

	dissolved, err := service.LeaveFamily(context.Background(), 42, 7, 0, true)
	if err != nil {
		t.Fatalf("leave family: %v", err)
	}
	if !dissolved {
		t.Fatal("expected family dissolution")
	}
	if repository.leaveCall != 1 || repository.leaveUserID != 42 || repository.leaveFamilyID != 7 {
		t.Fatalf("unexpected leave call: %+v", repository)
	}
}

func newTestService(t *testing.T, repository *fakeRepository) *Service {
	t.Helper()
	service, err := NewService(repository)
	if err != nil {
		t.Fatalf("create service: %v", err)
	}
	service.now = func() time.Time {
		return time.Date(2026, time.November, 16, 12, 0, 0, 0, time.UTC)
	}
	return service
}

func stringPointer(value string) *string {
	return &value
}
