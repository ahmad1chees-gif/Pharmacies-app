# Repository Agent Instructions — Pharmaceutical Ecosystem

This document defines the permanent engineering and operational instructions for all future work sessions in this repository.

## 1. Mandatory Project Context
- Read this file before starting any task.
- Review relevant architectural documentation and approved engineering decisions before modifying code.
- Treat project quality, maintainability, and implementation correctness as core engineering responsibilities.
- Do not perform architectural changes or alter approved decisions without a clear engineering justification and owner approval when required.

## 2. Permanent Commit Policy (Automatic Commit — Manual Push)
- Read `COMMIT_GUIDELINES.md` and follow it whenever preparing or creating any commit message.
- After completing each task, inspect all modified, added, and deleted files, review their diffs, and run the appropriate tests and checks.
- Select an accurate Conventional Commits message and create the local Git commit automatically after review and verification pass, without waiting for extra approval.
- Do not ask the owner to create commits manually.
- If changes are functionally independent, split them into separate commits as needed.
- Do not ask the owner to recreate or re-add `COMMIT_GUIDELINES.md` on every push; it is a permanent reference in the repository.

## 3. Git Safety
- Core rule: **Automatic Commit — Manual Push**.
- Automatic local `commit` is authorized only after reviewing all changed files and verifying that relevant tests and checks pass.
- Do **not** create a commit if tests fail, a critical issue remains, or unexpected/unknown changes appear; stop and notify the owner.
- Do **not** include unrelated pre-existing files or changes in a commit without verifying them first.
- After creating a commit, report the commit message, commit hash, and exact list of included files.
- If a valid initialized Git repository is available, create the local Git commit automatically after review and verification pass.
- **Never** push to GitHub automatically under any circumstance; always wait for explicit owner approval.
- If the active environment does not contain a valid initialized Git repository, do **not** claim that a commit was created and never fabricate a commit hash; report that limitation clearly and provide the exact Conventional Commits message(s).
- Never execute `amend`, `rebase`, `tag`, or rewrite Git history without explicit owner approval.
- Never delete the user's changes or ignore pre-existing modified files.

## 4. Engineering Quality
- Check side effects before editing any file.
- Preserve the approved Offline-First, privacy, and architectural constraints.
- Do not add dependencies, permissions, or external services without necessity and clear justification.
- Do not consider a task complete until the appropriate tests and verification checks have been run.
- Never claim a test or build succeeded unless it was actually executed.
- Clearly distinguish between local/JVM tests (such as Robolectric) and tests run on real physical devices or emulators.

## 5. Scope Control
- Do not modify files unrelated to the assigned task.
- Do not change design, architecture, Gradle configuration, or dependency versions unless necessary.
- Prefer the smallest correct and testable change.

## 6. Reporting
After every completed task, provide:
- A concise summary of what was executed.
- The list of added, modified, and deleted files.
- The diff for all changes.
- Actual test and verification results.
- Remaining limitations and risks.
- For each commit created under `COMMIT_GUIDELINES.md`: the commit message, commit hash, and included files (or a clear note explaining why no commit was created).
- Confirmation that no push was performed without explicit owner approval.

## 7. Owner Approval
- Final business and strategic decisions belong to the owner.
- Local commits follow the Automatic Commit policy above after checks pass.
- Remote pushes to GitHub, history-rewriting operations, and changes beyond the approved scope always require explicit owner approval.
