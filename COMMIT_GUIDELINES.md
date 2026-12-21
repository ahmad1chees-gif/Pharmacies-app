# Commit Guidelines — Pharmaceutical Ecosystem

This document defines the permanent, mandatory Git commit message policy for this repository. It applies to all future changes and is independent of any single task or fix.

## 1. Mandatory Review Before Every Commit Message
Read and follow this file before proposing or preparing any future commit message.

## 2. Message Format (Conventional Commits)
Use the Conventional Commits format for the subject line:

    type(scope): description

- Keep the subject line concise, imperative, and lowercase after the colon.
- Do not end the subject line with a period.
- Use a short, meaningful `scope` that reflects the affected area (for example: `navigation`, `ui`, `database`, `di`, `theme`, `test`, `build`, `ci`, `docs`, `repo`).
- When extra context is necessary, add a blank line followed by a short body describing what changed and why.

## 3. Approved Types
- `feat`: Add a new feature or user-facing capability.
- `fix`: Fix a bug or incorrect behavior.
- `refactor`: Restructure code without changing intended behavior.
- `test`: Add, update, or reorganize tests.
- `docs`: Update or add documentation.
- `build`: Modify build configuration, Gradle scripts, or dependencies.
- `ci`: Modify CI/CD workflows or automation pipelines.
- `perf`: Improve runtime, memory, or build performance.
- `chore`: Perform general maintenance that does not fit another type.

## 4. Accuracy and Evidence
- Describe only the changes that were actually made and verified.
- Never include unverified claims, assumed test results, or planned work that has not been implemented.

## 5. Language and Style
- Write all commit messages in clear, concise, professional English.

## 6. Atomic Scope of Changes
- Do not bundle functionally independent changes into a single commit without a clear engineering justification.
- Prefer separate commits when changes target distinct concerns (for example: a production fix vs. unrelated documentation or CI updates).

## 7. Automatic Commit After Every Successful Change
- After completing any future task successfully, inspect the modified, added, and deleted files, run the appropriate tests and checks, select a Conventional Commits message, and create the local Git commit automatically without waiting for extra approval.
- Do not ask the owner to create commits manually.
- If changes are functionally independent, split them into separate commits as needed.

## 8. Verify Actual Modified Files First
- Never draft or invent a commit message before inspecting the actual list of modified, added, and deleted files and reviewing their diffs.

## 9. General Policy Scope
- Keep this file generic and reusable for all future commits. Do not tie its rules to any specific past or current issue, bug, or feature.

## 10. Automatic Commit — Manual Push
- Core rule: **Automatic Commit — Manual Push**.
- Local Git commits are authorized and expected automatically after reviewing actual diffs and verifying that all appropriate tests and checks pass.
- Do **not** create a commit if tests fail, a critical issue remains, or unexpected/unknown changes are present; stop and notify the owner.
- Do **not** include unrelated pre-existing files or changes in a commit without verifying them first.
- After creating a commit, report the exact commit message, commit hash, and list of included files.
- **When Git is available:** Create the local Git commit automatically after completing a task whose review and appropriate checks pass (do not wait for extra approval).
- **Manual Push only:** **Never** push to GitHub automatically under any circumstance; explicit owner approval is always required before pushing.
- **When no valid Git repository exists:** Do **not** claim a commit was executed and never fabricate a commit hash; state the environment limitation clearly and provide the exact Conventional Commits message(s).
- Never execute `amend`, `rebase`, `tag`, or any history-rewriting command without explicit owner approval.
