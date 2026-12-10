package com.transport.auth.user.service;

import com.transport.auth.user.model.User;
import com.transport.auth.user.model.UserRole;
import com.transport.auth.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DemoUserInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoUserInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;

    public DemoUserInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.demo.username}") String username,
            @Value("${app.demo.password}") String password
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments arguments) {

        if (username.isBlank() || password.isBlank()) {
            throw new IllegalStateException("Las credenciales de demostración son obligatorias");
        }

        if (userRepository.existsByUsername(username)) {
            return;
        }

        userRepository.save(User.create(username, passwordEncoder.encode(password), UserRole.USER));

        log.atInfo()
                .addKeyValue("event", "demo.user.created")
                .log("Usuario de demostración creado");
    }
}
