package com.vessels.registry.api;

import com.vessels.registry.security.JwtCookieFilter;
import com.vessels.registry.security.JwtService;
import com.vessels.registry.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authManager;
    private final JwtService jwt;
    private final UserService users;
    private final boolean secureCookie;

    public AuthController(AuthenticationManager authManager, JwtService jwt, UserService users,
                          @Value("${app.jwt.secure-cookie:false}") boolean secureCookie) {
        this.authManager = authManager;
        this.jwt = jwt;
        this.users = users;
        this.secureCookie = secureCookie;
    }

    public record LoginRequest(
            @NotBlank(message = "Введите логин") String username,
            @NotBlank(message = "Введите пароль") String password) {
    }

    public record RegisterRequest(
            @NotBlank(message = "Имя пользователя не может быть пустым")
            @Size(min = 4, max = 20, message = "Имя пользователя должно быть от 4 до 20 символов")
            @Pattern(regexp = "[a-zA-Z0-9]*", message = "Только латинские буквы и цифры")
            String username,

            @NotBlank(message = "Пароль не может быть пустым")
            @Size(min = 6, max = 72, message = "Пароль должен быть от 6 до 72 символов")
            String password) {
    }

    public record UserResponse(String username, boolean admin) {

        static UserResponse from(String username, List<String> roles) {
            return new UserResponse(username, roles.contains("ROLE_ADMIN"));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(@Valid @RequestBody LoginRequest request) {
        Authentication auth = authManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
        List<String> roles = roles(auth);
        String token = jwt.issue(auth.getName(), roles);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(token, jwt.ttl()).toString())
                .body(UserResponse.from(auth.getName(), roles));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        users.register(request.username(), request.password());
        return new UserResponse(request.username(), false);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .build();
    }

    @GetMapping("/me")
    public UserResponse me(Authentication auth) {
        return UserResponse.from(auth.getName(), roles(auth));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> badCredentials() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Неверный логин или пароль"));
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(JwtCookieFilter.COOKIE, value)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/api")
                .maxAge(maxAge)
                .build();
    }

    private static List<String> roles(Authentication auth) {
        return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
    }
}
