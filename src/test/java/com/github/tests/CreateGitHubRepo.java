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

public class CreateGitHubRepo {

    private String bearerToken;
    private String owner;
    private final String repoName = "Api-testing-restcall";

    @BeforeClass
    public void setup() throws IOException {
        RestAssured.baseURI = "https://api.github.com";

        Properties props = new Properties();
        FileInputStream fis = new FileInputStream("src/test/resources/config.properties");
        props.load(fis);
        bearerToken = props.getProperty("github.token");
        fis.close();
    }

    @Test
    public void createRepository() {
        System.out.println("Starting Test...");

        // Step 1: Send request and extract full response object
        Response response = given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + bearerToken)
                .body("{"
                        + "\"name\":\"" + repoName + "\","
                        + "\"description\":\"Repository created via Rest Assured\""
                        + "}")
        .when()
                .post("/user/repos")
        .then()
                .log().all()
                .extract()
                .response();

        // Step 2: Pull individual fields out of the response body
        int statusCode = response.getStatusCode();
        String createdName = response.jsonPath().getString("name");
        String repoDescription = response.jsonPath().getString("description");
        String htmlUrl = response.jsonPath().getString("html_url");
        boolean isPrivate = response.jsonPath().getBoolean("private");

        // Capture owner login here for use in cleanup later
        owner = response.jsonPath().getString("owner.login");

        // Step 3: Print extracted values (useful for debugging/logging)
        System.out.println("Status Code: " + statusCode);
        System.out.println("Repo Name: " + createdName);
        System.out.println("Description: " + repoDescription);
        System.out.println("Repo URL: " + htmlUrl);
        System.out.println("Is Private: " + isPrivate);
        System.out.println("Owner: " + owner);

        // Step 4: Validate extracted values using TestNG assertions
        assertEquals(statusCode, 201, "Status code should be 201 Created");
        assertEquals(createdName, repoName, "Repo name mismatch");
        assertEquals(repoDescription, "Repository created via Rest Assured", "Description mismatch");
        assertNotNull(htmlUrl, "Repo URL should not be null");
        assertEquals(isPrivate, false, "Repo should be public");

        System.out.println("Test Finished.");
    }

    @AfterClass
    public void cleanup() {
        Response deleteResponse = given()
                .header("Authorization", "Bearer " + bearerToken)
        .when()
                .delete("/repos/" + owner + "/" + repoName)
        .then()
                .extract()
                .response();

        System.out.println("Cleanup status code: " + deleteResponse.getStatusCode());
        System.out.println("Repo deleted: " + repoName);
    }
}