package com.vessels.registry.security;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vessels.registry.domain.AppUser;
import com.vessels.registry.domain.Role;
import com.vessels.registry.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    UserRepository users;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    JwtService jwt;

    Cookie login(String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\", \"password\": \"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        Cookie cookie = result.getResponse().getCookie(JwtCookieFilter.COOKIE);
        assertNotNull(cookie);
        return cookie;
    }

    @Test
    void anonymousGets401() throws Exception {
        mvc.perform(get("/api/vessels")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void loginSetsHttpOnlyCookieThatAuthenticates() throws Exception {
        users.save(new AppUser("test-user", encoder.encode("secret-123"), Role.USER));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"test-user\", \"password\": \"secret-123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("test-user"))
                .andExpect(jsonPath("$.admin").value(false))
                .andExpect(header().string("Set-Cookie", allOf(
                        containsString(JwtCookieFilter.COOKIE + "="),
                        containsString("HttpOnly"),
                        containsString("SameSite=Strict"),
                        containsString("Path=/api"))));

        Cookie cookie = login("test-user", "secret-123");
        mvc.perform(get("/api/auth/me").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("test-user"));
        mvc.perform(get("/api/vessels").cookie(cookie)).andExpect(status().isOk());
    }

    @Test
    void wrongPasswordGets401() throws Exception {
        users.save(new AppUser("test-user", encoder.encode("secret-123"), Role.USER));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"test-user\", \"password\": \"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Неверный логин или пароль"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"nobody\", \"password\": \"wrong\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userCookieCanReadButNotWrite() throws Exception {
        users.save(new AppUser("reader", encoder.encode("secret-123"), Role.USER));
        Cookie cookie = login("reader", "secret-123");

        mvc.perform(get("/api/ports").cookie(cookie)).andExpect(status().isOk());
        mvc.perform(post("/api/ports").cookie(cookie).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/vessels/1").cookie(cookie)).andExpect(status().isForbidden());
    }

    @Test
    void adminCookieCanWrite() throws Exception {
        users.save(new AppUser("boss", encoder.encode("secret-123"), Role.ADMIN));
        Cookie cookie = login("boss", "secret-123");

        mvc.perform(get("/api/auth/me").cookie(cookie)).andExpect(jsonPath("$.admin").value(true));
        mvc.perform(post("/api/ports").cookie(cookie).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Тест-порт\", \"country\": \"ru\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.country").value("RU"));
    }

    @Test
    void forgedOrDamagedTokenIsRejected() throws Exception {
        String forged = new JwtService("another-secret-that-is-at-least-32-bytes-long", java.time.Duration.ofHours(1))
                .issue("boss", List.of("ROLE_ADMIN"));
        mvc.perform(get("/api/vessels").cookie(new Cookie(JwtCookieFilter.COOKIE, forged)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/vessels").cookie(new Cookie(JwtCookieFilter.COOKIE, "not-a-token")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void badCookieDoesNotBlockLogin() throws Exception {
        users.save(new AppUser("test-user", encoder.encode("secret-123"), Role.USER));

        mvc.perform(post("/api/auth/login").cookie(new Cookie(JwtCookieFilter.COOKIE, "expired"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"test-user\", \"password\": \"secret-123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void logoutClearsCookie() throws Exception {
        mvc.perform(post("/api/auth/logout"))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Set-Cookie", containsString("Max-Age=0")));
    }

    @Test
    void registerCreatesUserWithUserRole() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"newbie1\", \"password\": \"secret-123\"}"))
                .andExpect(status().isCreated());

        AppUser saved = users.findByUsername("newbie1").orElseThrow();
        assertTrue(saved.getRole() == Role.USER);
        assertTrue(encoder.matches("secret-123", saved.getPasswordHash()));
        login("newbie1", "secret-123");
    }

    @Test
    void registerValidatesFields() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"ab\", \"password\": \"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").value("Имя пользователя должно быть от 4 до 20 символов"))
                .andExpect(jsonPath("$.errors.password").value("Пароль должен быть от 6 до 72 символов"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"кириллица\", \"password\": \"secret-123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").value("Только латинские буквы и цифры"));
    }

    @Test
    void registerRejectsTakenName() throws Exception {
        users.save(new AppUser("taken", encoder.encode("secret-123"), Role.USER));

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"TAKEN\", \"password\": \"secret-123\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.username").value("Пользователь с таким именем уже существует"));
    }
}
