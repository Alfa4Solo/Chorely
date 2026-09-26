# Labels KinDo

## Тип
- `type:feature`
- `type:bug`
- `type:chore`
- `type:docs`

## Приоритет
- `priority:P0` — обязательно для MVP
- `priority:P1` — желательно, если позволяет время
- `priority:P2` — отложено; в текущую структуру не включается

## Эпики
- `epic:onboarding`
- `epic:tasks-kanban`
- `epic:points-bank`
- `epic:period-results`
- `epic:extras`
- `epic:infra`

## Оценка
- `estimate:1` — около 3 часов
- `estimate:2` — около 6 часов
- `estimate:3` — около 9 часов
- `estimate:5` — около 15 часов
- `estimate:8` — около 24 часов

## Статус
- `status:blocked`
- `status:ready-for-dev`

## Создание через GitHub CLI

```bash
gh label create 'type:feature' --repo Alfa4Solo/KinDo
gh label create 'type:bug' --repo Alfa4Solo/KinDo
gh label create 'type:chore' --repo Alfa4Solo/KinDo
gh label create 'type:docs' --repo Alfa4Solo/KinDo
for label in 'priority:P0' 'priority:P1' 'priority:P2' \
  'epic:onboarding' 'epic:tasks-kanban' 'epic:points-bank' \
  'epic:period-results' 'epic:extras' 'epic:infra' \
  'estimate:1' 'estimate:2' 'estimate:3' 'estimate:5' 'estimate:8' \
  'status:blocked' 'status:ready-for-dev'; do
  gh label create "$label" --repo Alfa4Solo/KinDo
 done
```

Labels are intentionally documented here so their colors and descriptions can be customized in the repository UI.
