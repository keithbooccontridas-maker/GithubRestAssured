# GitHub REST API Test Automation

This project provides automated test coverage for the GitHub REST API using Java, REST Assured, and TestNG. It validates CRUD operations for repository management and includes negative test scenarios for error handling.

## Tech Stack

- Java 17
- REST Assured 5.4.0
- TestNG 7.10.2
- Maven for dependency management

## Project Structure

```
src/test/java/com/github/tests/
├── CreateGitHubRepo.java          # Basic repository creation test
└── GitHubRepositoryCrudTest.java  # Full CRUD lifecycle + negative tests
```

The `src/main` directories are empty as this is a test-only project with no application code.

## Test Coverage

### CreateGitHubRepo.java
- Creates a public GitHub repository via POST /user/repos
- Validates response fields (name, description, URL, visibility)
- Cleans up the test repository after execution

### GitHubRepositoryCrudTest.java
- **CRUD Lifecycle** (executed in order via TestNG priorities):
  - Create repository (POST /user/repos)
  - Get repository details (GET /repos/{owner}/{repo})
  - Update repository description (PATCH /repos/{owner}/{repo})
  - List authenticated user repositories (GET /user/repos)
  - Delete repository (DELETE /repos/{owner}/{repo})

- **Negative Test Scenarios**:
  - Get non-existent repository (expects 404)
  - Create repository with missing required field (expects 422)
  - Request without Authorization header (expects 401)
  - Request with invalid token (expects 401)
  - Create repository with duplicate name (expects 422)

## Authentication

Tests require a GitHub Personal Access Token (PAT). The token is loaded in this order:
1. `GITHUB_TOKEN` environment variable (preferred)
2. `github.token` property in `src/test/resources/config.properties` (fallback)

If neither is found, tests fail fast with a clear error message.

The PAT must have the `repo` scope to create, read, update, and delete repositories.

## Running the Tests

### Run all tests:
```bash
mvn test
```

### Run specific test class:
```bash
mvn test -Dtest=CreateGitHubRepo
mvn test -Dtest=GitHubRepositoryCrudTest
```

### Run specific test method:
```bash
mvn test -Dtest=GitHubRepositoryCrudTest#createRepository
```

## Technical Challenge: PAT Scope and Conflict Handling

During development, two key issues emerged:

1. **PAT Scope Issue**: Initial test runs failed with 403 Forbidden when attempting to delete repositories. Investigation revealed the Personal Access Token lacked the `delete_repo` scope. Even though the token could create repositories, GitHub requires broader permissions for deletion. This was resolved by regenerating the PAT with the full `repo` scope.

2. **422 Conflict from Leftover Repos**: Tests occasionally failed with 422 Unprocessable Entity when creating repositories. Root cause analysis showed that previous test runs had left behind repositories when tests failed mid-execution. The solution was two-fold: (1) add unique timestamps to repository names to avoid naming conflicts, and (2) implement robust cleanup in `@AfterClass` with try-catch blocks to ensure deletion attempts even if individual test assertions fail.

## Possible Next Steps

- Add test data management using external JSON files instead of hardcoded request bodies
- Implement parameterized tests for multiple repository configurations (private/public, with/without issues, etc.)
- Add integration with a CI/CD pipeline for automated test execution
- Extend coverage to additional GitHub API endpoints (issues, pull requests, branches)
