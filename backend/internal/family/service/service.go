package service

import (
	"context"
	"crypto/rand"
	"errors"
	"fmt"
	"strings"
	"time"

	"chorly/m/internal/family"
	"chorly/m/internal/models"
)

const (
	maxFamilyNameLength      = 100
	maxRoleDisplayNameLength = 30
	inviteCodeLength         = 8
)

var inviteCodeAlphabet = []byte("ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789")

type Repository interface {
	CreateFamily(context.Context, int64, string, string, time.Time) (*models.Family, *models.FamilyMember, error)
	GetFamilyByID(context.Context, int64) (*models.Family, error)
	GetFamilyMember(context.Context, int64, int64) (*models.FamilyMember, error)
	GetJoinPreview(context.Context, string) (*models.FamilyJoinPreview, error)
	JoinFamily(context.Context, int64, string, time.Time) (*models.FamilyMember, error)
	ListMembers(context.Context, int64) ([]models.FamilyMember, error)
	UpdateMemberRole(context.Context, int64, int64, int64, string) (*models.FamilyMember, error)
	UpdateMemberRoleName(context.Context, int64, int64, int64, *string) (*models.FamilyMember, error)
	UpdateFamilyName(context.Context, int64, int64, string) (*models.Family, error)
	LeaveFamily(context.Context, int64, int64, int64, bool) (bool, error)
	DeleteFamily(context.Context, int64, int64) error
}

type Service struct {
	repository Repository
	now        func() time.Time
}

func NewService(repo Repository) (*Service, error) {
	if repo == nil {
		return nil, errors.New("family repository is nil")
	}
	return &Service{repository: repo, now: time.Now}, nil
}

func (s *Service) CreateFamily(ctx context.Context, userID int64, name string) (*models.Family, *models.FamilyMember, error) {
	name = strings.TrimSpace(name)
	if name == "" || len(name) > maxFamilyNameLength {
		return nil, nil, fmt.Errorf("%w: invalid family name", family.ErrInvalidInput)
	}

	inviteCode, err := newInviteCode()
	if err != nil {
		return nil, nil, err
	}

	return s.repository.CreateFamily(ctx, userID, name, inviteCode, s.now())
}

func (s *Service) GetFamily(ctx context.Context, userID, familyGroupID int64) (*models.Family, *models.FamilyMember, error) {
	familyGroup, err := s.repository.GetFamilyByID(ctx, familyGroupID)
	if err != nil {
		return nil, nil, err
	}

	member, err := s.repository.GetFamilyMember(ctx, userID, familyGroupID)
	if err != nil {
		return nil, nil, err
	}

	return familyGroup, member, nil
}

func (s *Service) GetJoinPreview(ctx context.Context, inviteCode string) (*models.FamilyJoinPreview, error) {
	inviteCode = normalizeInviteCode(inviteCode)
	if !validInviteCode(inviteCode) {
		return nil, fmt.Errorf("%w: invalid invite code", family.ErrInvalidInput)
	}
	return s.repository.GetJoinPreview(ctx, inviteCode)
}

func (s *Service) JoinFamily(ctx context.Context, userID int64, inviteCode string) (*models.FamilyMember, error) {
	inviteCode = normalizeInviteCode(inviteCode)
	if !validInviteCode(inviteCode) {
		return nil, fmt.Errorf("%w: invalid invite code", family.ErrInvalidInput)
	}
	return s.repository.JoinFamily(ctx, userID, inviteCode, s.now())
}

func (s *Service) ListMembers(ctx context.Context, userID, familyGroupID int64) ([]models.FamilyMember, error) {
	if _, err := s.repository.GetFamilyMember(ctx, userID, familyGroupID); err != nil {
		return nil, err
	}
	return s.repository.ListMembers(ctx, familyGroupID)
}

func (s *Service) UpdateMemberRole(ctx context.Context, requesterID, familyGroupID, memberID int64, role string) (*models.FamilyMember, error) {
	role = strings.ToLower(strings.TrimSpace(role))
	if role != "parent" && role != "child" {
		return nil, fmt.Errorf("%w: role must be parent or child", family.ErrInvalidInput)
	}
	return s.repository.UpdateMemberRole(ctx, requesterID, familyGroupID, memberID, role)
}

func (s *Service) UpdateMemberRoleName(ctx context.Context, requesterID, familyGroupID, memberID int64, roleDisplayName *string) (*models.FamilyMember, error) {
	if roleDisplayName != nil {
		value := strings.TrimSpace(*roleDisplayName)
		if value == "" || len(value) > maxRoleDisplayNameLength {
			return nil, fmt.Errorf("%w: invalid role display name", family.ErrInvalidInput)
		}
		roleDisplayName = &value
	}
	return s.repository.UpdateMemberRoleName(ctx, requesterID, familyGroupID, memberID, roleDisplayName)
}

func (s *Service) RenameFamily(ctx context.Context, userID, familyGroupID int64, name string) (*models.Family, error) {
	name = strings.TrimSpace(name)
	if name == "" || len(name) > maxFamilyNameLength {
		return nil, fmt.Errorf("%w: invalid family name", family.ErrInvalidInput)
	}
	return s.repository.UpdateFamilyName(ctx, userID, familyGroupID, name)
}

func (s *Service) LeaveFamily(ctx context.Context, userID, familyGroupID, successorID int64, confirmDeletion bool) (bool, error) {
	return s.repository.LeaveFamily(ctx, userID, familyGroupID, successorID, confirmDeletion)
}

func (s *Service) DeleteFamily(ctx context.Context, userID, familyGroupID int64) error {
	return s.repository.DeleteFamily(ctx, userID, familyGroupID)
}

func newInviteCode() (string, error) {
	raw := make([]byte, inviteCodeLength)
	if _, err := rand.Read(raw); err != nil {
		return "", fmt.Errorf("generate invite code: %w", err)
	}

	for i := range raw {
		raw[i] = inviteCodeAlphabet[int(raw[i])%len(inviteCodeAlphabet)]
	}
	return string(raw), nil
}

func normalizeInviteCode(code string) string {
	return strings.ToUpper(strings.TrimSpace(code))
}

func validInviteCode(code string) bool {
	if len(code) != inviteCodeLength {
		return false
	}
	for _, char := range code {
		if (char < 'A' || char > 'Z') && (char < '0' || char > '9') {
			return false
		}
	}
	return true
}
