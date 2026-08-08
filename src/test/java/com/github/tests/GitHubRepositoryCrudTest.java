package com.github.tests;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

public class GitHubRepositoryCrudTest {

    private String bearerToken;
    private String owner;
    private final String repoName = "api-test-crud-repo-" + System.currentTimeMillis();
    private final String repoNameForConflict = "api-test-conflict-repo-" + System.currentTimeMillis();
    private boolean repoCreated = false;
    private boolean conflictRepoCreated = false;

    @BeforeClass
    public void setup() throws IOException {
        RestAssured.baseURI = "https://api.github.com";

        // Try environment variable first, fallback to config.properties
        String envToken = System.getenv("GITHUB_TOKEN");
        if (envToken != null && !envToken.isEmpty()) {
            bearerToken = envToken;
            System.out.println("Using token from GITHUB_TOKEN environment variable");
        } else {
            Properties props = new Properties();
            FileInputStream fis = new FileInputStream("src/test/resources/config.properties");
            props.load(fis);
            bearerToken = props.getProperty("github.token");
            fis.close();
            System.out.println("Using token from config.properties");
        }

        if (bearerToken == null || bearerToken.isEmpty()) {
            throw new IllegalStateException("GitHub token not found. Set GITHUB_TOKEN environment variable or add github.token to config.properties");
        }
    }

    @Test(priority = 1)
    public void createRepository() {
        System.out.println("Test: Create Repository");

        Response response = given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + bearerToken)
                .body("{"
                        + "\"name\":\"" + repoName + "\","
                        + "\"description\":\"Test repository for CRUD operations\""
                        + "}")
        .when()
                .post("/user/repos")
        .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();
        String createdName = response.jsonPath().getString("name");
        String repoDescription = response.jsonPath().getString("description");
        String htmlUrl = response.jsonPath().getString("html_url");
        boolean isPrivate = response.jsonPath().getBoolean("private");

        owner = response.jsonPath().getString("owner.login");

        System.out.println("Status Code: " + statusCode);
        System.out.println("Repo Name: " + createdName);
        System.out.println("Description: " + repoDescription);
        System.out.println("Repo URL: " + htmlUrl);
        System.out.println("Is Private: " + isPrivate);
        System.out.println("Owner: " + owner);

        assertEquals(statusCode, 201, "Status code should be 201 Created");
        assertEquals(createdName, repoName, "Repo name mismatch");
        assertEquals(repoDescription, "Test repository for CRUD operations", "Description mismatch");
        assertNotNull(htmlUrl, "Repo URL should not be null");
        assertEquals(isPrivate, false, "Repo should be public");

        repoCreated = true;
    }

    @Test(priority = 2, dependsOnMethods = "createRepository")
    public void getRepositoryDetails() {
        System.out.println("Test: Get Repository Details");

        Response response = given()
                .header("Authorization", "Bearer " + bearerToken)
        .when()
                .get("/repos/" + owner + "/" + repoName)
        .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();
        String repoNameResponse = response.jsonPath().getString("name");
        String description = response.jsonPath().getString("description");

        System.out.println("Status Code: " + statusCode);
        System.out.println("Repo Name: " + repoNameResponse);
        System.out.println("Description: " + description);

        assertEquals(statusCode, 200, "Status code should be 200 OK");
        assertEquals(repoNameResponse, repoName, "Reponame mismatch");
        assertEquals(description, "Test repository for CRUD operations", "Description mismatch");
    }

    @Test(priority = 3, dependsOnMethods = "getRepositoryDetails")
    public void updateRepositoryDescription() {
        System.out.println("Test: Update Repository Description");

        Response response = given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + bearerToken)
                .body("{"
                        + "\"description\":\"Updated description via PATCH\""
                        + "}")
        .when()
                .patch("/repos/" + owner + "/" + repoName)
        .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();
        String updatedDescription = response.jsonPath().getString("description");

        System.out.println("Status Code: " + statusCode);
        System.out.println("Updated Description: " + updatedDescription);

        assertEquals(statusCode, 200, "Status code should be 200 OK");
        assertEquals(updatedDescription, "Updated description via PATCH", "Description should be updated");
    }

    @Test(priority = 4)
    public void listAuthenticatedUserRepositories() {
        System.out.println("Test: List Authenticated User Repositories");

        Response response = given()
                .header("Authorization", "Bearer " + bearerToken)
        .when()
                .get("/user/repos")
        .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();
        int repoCount = response.jsonPath().getList("$").size();

        System.out.println("Status Code: " + statusCode);
        System.out.println("Repository Count: " + repoCount);

        assertEquals(statusCode, 200, "Status code should be 200 OK");
        assertTrue(repoCount > 0, "User should have at least one repository");
    }

    @Test(priority = 5, dependsOnMethods = "updateRepositoryDescription")
    public void deleteRepository() {
        System.out.println("Test: Delete Repository");

        Response response = given()
                .header("Authorization", "Bearer " + bearerToken)
        .when()
                .delete("/repos/" + owner + "/" + repoName)
        .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();

        System.out.println("Status Code: " + statusCode);

        assertEquals(statusCode, 204, "Status code should be 204 No Content");

        repoCreated = false;
    }

    @Test(priority = 6)
    public void getNonExistentRepository() {
        System.out.println("Test: Get Non-Existent Repository - Expect 404");

        Response response = given()
                .header("Authorization", "Bearer " + bearerToken)
        .when()
                .get("/repos/" + owner + "/this-repo-does-not-exist-12345")
        .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();

        System.out.println("Status Code: " + statusCode);

        assertEquals(statusCode, 404, "Status code should be 404 Not Found");
    }

    @Test(priority = 7)
    public void createRepositoryMissingRequiredField() {
        System.out.println("Test: Create Repository with Missing Required Field - Expect 422");

        Response response = given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + bearerToken)
                .body("{"
                        + "\"description\":\"Repository without name\""
                        + "}")
        .when()
                .post("/user/repos")
        .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();

        System.out.println("Status Code: " + statusCode);

        assertEquals(statusCode, 422, "Status code should be 422 Unprocessable Entity");
    }

    @Test(priority = 8)
    public void requestWithoutAuthorizationHeader() {
        System.out.println("Test: Request Without Authorization Header - Expect 401");

        Response response = given()
                .contentType(ContentType.JSON)
                .body("{"
                        + "\"name\":\"test-repo-no-auth\""
                        + "}")
        .when()
                .post("/user/repos")
        .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();

        System.out.println("Status Code: " + statusCode);

        assertEquals(statusCode, 401, "Status code should be 401 Unauthorized");
    }

    @Test(priority = 9)
    public void requestWithInvalidToken() {
        System.out.println("Test: Request with Invalid Token - Expect 401");

        Response response = given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer invalid-garbage-token-12345")
                .body("{"
                        + "\"name\":\"test-repo-invalid-token\""
                        + "}")
        .when()
                .post("/user/repos")
        .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();

        System.out.println("Status Code: " + statusCode);

        assertEquals(statusCode, 401, "Status code should be 401 Unauthorized");
    }

    @Test(priority = 10)
    public void createRepositoryWithExistingName() {
        System.out.println("Test: Create Repository with Existing Name - Expect 422");

        // First, create the repository
        Response createResponse = given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + bearerToken)
                .body("{"
                        + "\"name\":\"" + repoNameForConflict + "\","
                        + "\"description\":\"Repository for conflict test\""
                        + "}")
        .when()
                .post("/user/repos")
        .then()
                .log().all()
                .extract()
                .response();

        assertEquals(createResponse.getStatusCode(), 201, "First creation should succeed");
        conflictRepoCreated = true;
        owner = createResponse.jsonPath().getString("owner.login");

        // Try to create again with same name
        Response conflictResponse = given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + bearerToken)
                .body("{"
                        + "\"name\":\"" + repoNameForConflict + "\","
                        + "\"description\":\"Duplicate repository\""
                        + "}")
        .when()
                .post("/user/repos")
        .then()
                .log().all()
                .extract()
                .response();

        int statusCode = conflictResponse.getStatusCode();

        System.out.println("Conflict Status Code: " + statusCode);

        assertEquals(statusCode, 422, "Status code should be 422 Unprocessable Entity for duplicate name");
    }

    @AfterClass
    public void cleanup() {
        // Clean up the main CRUD test repository if it still exists
        if (repoCreated && owner != null) {
            try {
                Response deleteResponse = given()
                        .header("Authorization", "Bearer " + bearerToken)
                .when()
                        .delete("/repos/" + owner + "/" + repoName)
                .then()
                        .extract()
                        .response();

                System.out.println("Cleanup status code for " + repoName + ": " + deleteResponse.getStatusCode());
                System.out.println("Repo deleted: " + repoName);
            } catch (Exception e) {
                System.out.println("Error cleaning up " + repoName + ": " + e.getMessage());
            }
        }

        // Clean up the conflict test repository if it was created
        if (conflictRepoCreated && owner != null) {
            try {
                Response deleteResponse = given()
                        .header("Authorization", "Bearer " + bearerToken)
                .when()
                        .delete("/repos/" + owner + "/" + repoNameForConflict)
                .then()
                        .extract()
                        .response();

                System.out.println("Cleanup status code for " + repoNameForConflict + ": " + deleteResponse.getStatusCode());
                System.out.println("Repo deleted: " + repoNameForConflict);
            } catch (Exception e) {
                System.out.println("Error cleaning up " + repoNameForConflict + ": " + e.getMessage());
            }
        }
    }
}
