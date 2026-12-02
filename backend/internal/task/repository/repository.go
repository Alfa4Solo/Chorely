package repository

import (
	"context"
	"database/sql"
	"errors"
	"fmt"
	"time"

	"chorly/m/internal/models"
	"chorly/m/internal/task"
)

type TaskRepository struct {
	db *sql.DB
}

func NewTaskRepository(db *sql.DB) *TaskRepository {
	return &TaskRepository{db: db}
}

func (r *TaskRepository) CreateTask(ctx context.Context, creatorID int64, input task.CreateInput, now time.Time) (*models.Task, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, fmt.Errorf("begin create task transaction: %w", err)
	}
	defer tx.Rollback()

	if err := lockFamily(ctx, tx, input.FamilyGroupID); err != nil {
		return nil, err
	}
	role, err := getMemberRole(ctx, tx, creatorID, input.FamilyGroupID)
	if err != nil {
		return nil, err
	}
	if role != "parent" {
		return nil, task.ErrForbidden
	}
	if input.AssigneeID != nil {
		if _, err := getMemberRole(ctx, tx, *input.AssigneeID, input.FamilyGroupID); err != nil {
			return nil, err
		}
	}

	periodID, err := ensureActivePeriod(ctx, tx, input.FamilyGroupID, now)
	if err != nil {
		return nil, err
	}

	created, err := scanTask(tx.QueryRowContext(ctx, CreateTask,
		input.FamilyGroupID,
		creatorID,
		input.AssigneeID,
		input.Name,
		input.Description,
		input.Points,
		input.DueAt,
		periodID,
	))
	if err != nil {
		return nil, fmt.Errorf("create task: %w", err)
	}
	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit create task transaction: %w", err)
	}
	return created, nil
}

func (r *TaskRepository) ListTasks(ctx context.Context, requesterID, familyGroupID int64) ([]models.Task, error) {
	role, err := getMemberRole(ctx, r.db, requesterID, familyGroupID)
	if err != nil {
		return nil, err
	}

	var rows *sql.Rows
	if role == "parent" {
		rows, err = r.db.QueryContext(ctx, ListFamilyTasks, familyGroupID)
	} else {
		rows, err = r.db.QueryContext(ctx, ListVisibleChildTasks, familyGroupID, requesterID)
	}
	if err != nil {
		return nil, fmt.Errorf("list tasks: %w", err)
	}
	defer rows.Close()

	tasks := []models.Task{}
	for rows.Next() {
		item, err := scanTask(rows)
		if err != nil {
			return nil, fmt.Errorf("scan task: %w", err)
		}
		tasks = append(tasks, *item)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate tasks: %w", err)
	}
	return tasks, nil
}

func (r *TaskRepository) GetTask(ctx context.Context, requesterID, taskID int64) (*models.Task, error) {
	item, err := scanTask(r.db.QueryRowContext(ctx, GetTask, taskID))
	if errors.Is(err, sql.ErrNoRows) {
		return nil, task.ErrTaskNotFound
	}
	if err != nil {
		return nil, fmt.Errorf("load task: %w", err)
	}

	role, err := getMemberRole(ctx, r.db, requesterID, item.FamilyGroupID)
	if err != nil {
		return nil, err
	}
	if role != "parent" && !childCanSee(item, requesterID) {
		return nil, task.ErrForbidden
	}
	return item, nil
}

func (r *TaskRepository) UpdateTask(ctx context.Context, requesterID, taskID int64, input task.UpdateInput, now time.Time) (*models.Task, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, fmt.Errorf("begin update task transaction: %w", err)
	}
	defer tx.Rollback()

	current, role, err := lockTaskAndCheckParent(ctx, tx, requesterID, taskID)
	if err != nil {
		return nil, err
	}
	_ = role
	if current.Status == task.StatusDone {
		return nil, task.ErrInvalidTransition
	}
	if input.UpdateAssignee {
		if current.Status != task.StatusTodo {
			return nil, task.ErrInvalidTransition
		}
		if input.AssigneeID != nil {
			if _, err := getMemberRole(ctx, tx, *input.AssigneeID, current.FamilyGroupID); err != nil {
				return nil, err
			}
		}
	}

	updated, err := scanTask(tx.QueryRowContext(ctx, UpdateTask,
		taskID,
		input.Name,
		input.UpdateDescription,
		input.Description,
		input.UpdateAssignee,
		input.AssigneeID,
		input.Points,
		input.UpdateDueAt,
		input.DueAt,
		now,
	))
	if err != nil {
		return nil, fmt.Errorf("update task: %w", err)
	}
	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit update task transaction: %w", err)
	}
	return updated, nil
}

func (r *TaskRepository) DeleteTask(ctx context.Context, requesterID, taskID int64, now time.Time) error {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return fmt.Errorf("begin delete task transaction: %w", err)
	}
	defer tx.Rollback()

	if _, _, err := lockTaskAndCheckParent(ctx, tx, requesterID, taskID); err != nil {
		return err
	}
	if _, err := tx.ExecContext(ctx, SoftDeleteTask, taskID, now); err != nil {
		return fmt.Errorf("soft delete task: %w", err)
	}
	if err := tx.Commit(); err != nil {
		return fmt.Errorf("commit delete task transaction: %w", err)
	}
	return nil
}

func (r *TaskRepository) DoTask(ctx context.Context, userID, taskID int64, now time.Time) (*models.Task, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, fmt.Errorf("begin do task transaction: %w", err)
	}
	defer tx.Rollback()

	current, err := lockTask(ctx, tx, taskID)
	if err != nil {
		return nil, err
	}
	if _, err := getMemberRole(ctx, tx, userID, current.FamilyGroupID); err != nil {
		return nil, err
	}
	if current.Status != task.StatusTodo {
		return nil, task.ErrInvalidTransition
	}
	if current.AssigneeID != nil && *current.AssigneeID != userID {
		return nil, task.ErrForbidden
	}

	updated, err := scanTask(tx.QueryRowContext(ctx, DoTask, taskID, userID, now))
	if err != nil {
		return nil, fmt.Errorf("start task: %w", err)
	}
	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit do task transaction: %w", err)
	}
	return updated, nil
}

func (r *TaskRepository) CompleteTask(ctx context.Context, userID, taskID int64, now time.Time) (*models.Task, error) {
	return r.transitionAssignedTask(ctx, userID, taskID, now, task.StatusInProgress, CompleteTask, "complete task")
}

func (r *TaskRepository) ApproveTask(ctx context.Context, requesterID, taskID int64, now time.Time) (*models.Task, error) {
	return r.transitionParentTask(ctx, requesterID, taskID, now, ApproveTask, "approve task", true)
}

func (r *TaskRepository) RejectTask(ctx context.Context, requesterID, taskID int64, now time.Time) (*models.Task, error) {
	return r.transitionParentTask(ctx, requesterID, taskID, now, RejectTask, "reject task", false)
}

func (r *TaskRepository) transitionAssignedTask(ctx context.Context, userID, taskID int64, now time.Time, requiredStatus string, query string, action string) (*models.Task, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, fmt.Errorf("begin %s transaction: %w", action, err)
	}
	defer tx.Rollback()

	current, err := lockTask(ctx, tx, taskID)
	if err != nil {
		return nil, err
	}
	if _, err := getMemberRole(ctx, tx, userID, current.FamilyGroupID); err != nil {
		return nil, err
	}
	if current.AssigneeID == nil || *current.AssigneeID != userID {
		return nil, task.ErrForbidden
	}
	if current.Status != requiredStatus {
		return nil, task.ErrInvalidTransition
	}

	updated, err := scanTask(tx.QueryRowContext(ctx, query, taskID, now))
	if err != nil {
		return nil, fmt.Errorf("%s: %w", action, err)
	}
	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit %s transaction: %w", action, err)
	}
	return updated, nil
}

func (r *TaskRepository) transitionParentTask(ctx context.Context, requesterID, taskID int64, now time.Time, query string, action string, accruePoints bool) (*models.Task, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, fmt.Errorf("begin %s transaction: %w", action, err)
	}
	defer tx.Rollback()

	current, _, err := lockTaskAndCheckParent(ctx, tx, requesterID, taskID)
	if err != nil {
		return nil, err
	}
	if current.Status != task.StatusPendingReview {
		return nil, task.ErrInvalidTransition
	}

	updated, err := scanTask(tx.QueryRowContext(ctx, query, taskID, now))
	if err != nil {
		return nil, fmt.Errorf("%s: %w", action, err)
	}
	if accruePoints {
		if err := accrueTaskPoints(ctx, tx, updated); err != nil {
			return nil, err
		}
	}
	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit %s transaction: %w", action, err)
	}
	return updated, nil
}

func accrueTaskPoints(ctx context.Context, tx *sql.Tx, item *models.Task) error {
	if item.AssigneeID == nil || item.Points <= 0 {
		return nil
	}

	if _, err := tx.ExecContext(ctx, InsertPointsTransaction,
		item.FamilyGroupID,
		*item.AssigneeID,
		item.ID,
		item.Points,
		"accrual",
	); err != nil {
		return fmt.Errorf("insert points accrual: %w", err)
	}
	if _, err := tx.ExecContext(ctx, EnsureBank, item.FamilyGroupID); err != nil {
		return fmt.Errorf("ensure family bank: %w", err)
	}
	if _, err := tx.ExecContext(ctx, AddBankBalance, item.FamilyGroupID, item.Points); err != nil {
		return fmt.Errorf("add bank balance: %w", err)
	}
	if _, err := tx.ExecContext(ctx, InsertPointsTransaction,
		item.FamilyGroupID,
		*item.AssigneeID,
		item.ID,
		item.Points,
		"bank_deposit",
	); err != nil {
		return fmt.Errorf("insert bank deposit: %w", err)
	}
	return nil
}

func lockTaskAndCheckParent(ctx context.Context, tx *sql.Tx, requesterID, taskID int64) (*models.Task, string, error) {
	current, err := lockTask(ctx, tx, taskID)
	if err != nil {
		return nil, "", err
	}
	role, err := getMemberRole(ctx, tx, requesterID, current.FamilyGroupID)
	if err != nil {
		return nil, "", err
	}
	if role != "parent" {
		return nil, "", task.ErrForbidden
	}
	return current, role, nil
}

func lockFamily(ctx context.Context, tx *sql.Tx, familyGroupID int64) error {
	var id int64
	if err := tx.QueryRowContext(ctx, LockFamilyForUpdate, familyGroupID).Scan(&id); err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return task.ErrFamilyNotFound
		}
		return fmt.Errorf("lock family: %w", err)
	}
	return nil
}

func getMemberRole(ctx context.Context, queryer interface {
	QueryRowContext(context.Context, string, ...any) *sql.Row
}, userID, familyGroupID int64) (string, error) {
	var role string
	if err := queryer.QueryRowContext(ctx, GetMemberRole, userID, familyGroupID).Scan(&role); err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return "", task.ErrNotFamilyMember
		}
		return "", fmt.Errorf("load family member role: %w", err)
	}
	return role, nil
}

func ensureActivePeriod(ctx context.Context, tx *sql.Tx, familyGroupID int64, now time.Time) (int64, error) {
	periodDate := now.UTC().Format("2006-01-02")
	var periodID int64
	err := tx.QueryRowContext(ctx, FindActivePeriod, familyGroupID, periodDate).Scan(&periodID)
	if err == nil {
		return periodID, nil
	}
	if !errors.Is(err, sql.ErrNoRows) {
		return 0, fmt.Errorf("find active period: %w", err)
	}
	if err := tx.QueryRowContext(ctx, CreateActivePeriod, familyGroupID, periodDate).Scan(&periodID); err != nil {
		return 0, fmt.Errorf("create active period: %w", err)
	}
	return periodID, nil
}

func childCanSee(item *models.Task, userID int64) bool {
	if item.AssigneeID != nil && *item.AssigneeID == userID {
		return true
	}
	return item.AssigneeID == nil && item.Status == task.StatusTodo
}

func lockTask(ctx context.Context, tx *sql.Tx, taskID int64) (*models.Task, error) {
	item, err := scanTask(tx.QueryRowContext(ctx, LockTaskForUpdate, taskID))
	if errors.Is(err, sql.ErrNoRows) {
		return nil, task.ErrTaskNotFound
	}
	if err != nil {
		return nil, fmt.Errorf("lock task: %w", err)
	}
	return item, nil
}

type rowScanner interface {
	Scan(dest ...any) error
}

func scanTask(row rowScanner) (*models.Task, error) {
	item := &models.Task{}
	err := row.Scan(
		&item.ID,
		&item.FamilyGroupID,
		&item.CreatorID,
		&item.AssigneeID,
		&item.TaskName,
		&item.Description,
		&item.Status,
		&item.Points,
		&item.DueAt,
		&item.PeriodID,
		&item.CreatedAt,
		&item.UpdatedAt,
		&item.DeletedAt,
	)
	if err != nil {
		return nil, err
	}
	return item, nil
}
