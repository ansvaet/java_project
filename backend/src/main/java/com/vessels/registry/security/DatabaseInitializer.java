package com.vessels.registry.security;

import com.vessels.registry.domain.Role;
import com.vessels.registry.repository.UserRepository;
import com.vessels.registry.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;


@Component
public class DatabaseInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseInitializer.class);

    private final UserRepository users;
    private final UserService userService;
    private final String adminUsername;
    private final String adminPassword;

    public DatabaseInitializer(UserRepository users, UserService userService,
                               @Value("${app.admin.username:admin}") String adminUsername,
                               @Value("${app.admin.password:admin}") String adminPassword) {
        this.users = users;
        this.userService = userService;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) {
            return;
        }
        userService.create(adminUsername, adminPassword, Role.ADMIN);
        log.warn("Пользователей не было: создан администратор «{}». Смените пароль через ADMIN_PASSWORD до запуска на сервере",
                adminUsername);
    }
}
