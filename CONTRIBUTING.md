# Git Conventions

## Commit Message (Conventional Commits)
- Format: `<type>(<scope>)!: <subject>`
- Types: feat, fix, docs, style, refactor, perf, test, build, ci, chore, revert
- Use imperative subject, 50 chars around.
- BREAKING CHANGE는 `!` 또는 footer에 `BREAKING CHANGE:`로 명시.
- Ex)
  - feat(api): add /api/cci/calc endpoint
  - fix(build): springdoc version to 2.8.13

## Branch Naming
- feature/<scope>-<short-desc>[-<issue#>]
- fix/<scope>-<short-desc>[-<issue#>]
- chore/<scope>-<short-desc>
- Ex) feature/api-cci-calc-#42

## Pull Request
- Title = 주요 커밋 형식 유지
- Body = What / Why / Test / Screenshots
- Link issues: Closes #42
- Labels: type/area/breaking 등

## Releases & Tags
- SemVer: vMAJOR.MINOR.PATCH
- Mapping: feat→MINOR, fix→PATCH, BREAKING→MAJOR
- Example: v0.3.1

## Merge & Protections
- Prefer Squash merge
- Main 보호: 1–2 approvals + CI green
- Keep PR up-to-date via rebase

## Tooling (optional)
- Commit linting (commitlint or gitlint)
- CI: build/test pass required
