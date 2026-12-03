package com.vessels.registry.service;

import com.vessels.registry.domain.AppUser;
import com.vessels.registry.domain.Role;
import com.vessels.registry.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    /** BCrypt uses only the first 72 bytes of a password and refuses longer ones. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    /** Self-registration always gives the USER role; admins are created by DatabaseInitializer. */
    @Transactional
    public AppUser register(String username, String password) {
        if (users.existsByUsernameIgnoreCase(username)) {
            throw new RuleViolationException("username", "Пользователь с таким именем уже существует");
        }
        return create(username, password, Role.USER);
    }

    @Transactional
    public AppUser create(String username, String password, Role role) {
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new RuleViolationException("password", "Пароль слишком длинный");
        }
        return users.save(new AppUser(username, encoder.encode(password), role));
    }
}
