package com.mywebsite.backend;

import com.mywebsite.backend.dto.AuthResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Real HTTP server: MockMvc skips the /error dispatch, which is where error statuses were turned into 403
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired TestRestTemplate rest;

    private String email;
    private String token;

    @BeforeEach
    void setUp() {
        email = UUID.randomUUID() + "@test.com";
        token = rest.postForObject("/api/auth/register", registration(email), AuthResponse.class).getToken();
    }

    @Test
    void register_existingEmailReturns400() {
        assertEquals(HttpStatus.BAD_REQUEST, post("/api/auth/register", registration(email)));
    }

    @Test
    void login_validCredentialsReturns200() {
        assertEquals(HttpStatus.OK, post("/api/auth/login", credentials(email, "secret1")));
    }

    @Test
    void login_wrongPasswordReturns401() {
        assertEquals(HttpStatus.UNAUTHORIZED, post("/api/auth/login", credentials(email, "wrong")));
    }

    @Test
    void login_unknownEmailReturns401() {
        assertEquals(HttpStatus.UNAUTHORIZED, post("/api/auth/login", credentials("nobody@test.com", "secret1")));
    }

    @Test
    void protectedRoute_unknownBoardReturns404() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);

        HttpStatusCode status = rest.exchange("/api/boards/999999/cards", HttpMethod.GET,
                new HttpEntity<>(headers), String.class).getStatusCode();

        assertEquals(HttpStatus.NOT_FOUND, status);
    }

    @Test
    void protectedRoute_noTokenReturns403() {
        assertEquals(HttpStatus.FORBIDDEN,
                rest.getForEntity("/api/boards/999999/cards", String.class).getStatusCode());
    }

    private HttpStatusCode post(String path, Map<String, String> body) {
        return rest.postForEntity(path, body, String.class).getStatusCode();
    }

    private Map<String, String> registration(String email) {
        return Map.of("username", "User", "email", email, "password", "secret1");
    }

    private Map<String, String> credentials(String email, String password) {
        return Map.of("email", email, "password", password);
    }
}
