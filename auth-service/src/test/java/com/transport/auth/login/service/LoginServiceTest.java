package com.transport.auth.login.service;

import com.transport.auth.login.dto.LoginRequest;
import com.transport.auth.login.dto.TokenResponse;
import com.transport.auth.security.AuthenticationConfig;
import com.transport.auth.user.model.User;
import com.transport.auth.user.model.UserRole;
import com.transport.auth.user.repository.UserRepository;
import com.transport.auth.user.service.DatabaseUserDetailsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Mock
    private UserRepository userRepository;

    @Mock
    private TokenService tokenService;

    private LoginService loginService;

    @BeforeEach
    void setUp() {
        loginService = new LoginService(
                new AuthenticationConfig().authenticationManager(
                        new DatabaseUserDetailsService(userRepository), passwordEncoder
                ),
                tokenService
        );
    }

    @Test
    void shouldIssueTokenForValidCredentials() {

        givenUser(createUser());
        TokenResponse token = new TokenResponse("jwt", "Bearer", 900);
        when(tokenService.issue("demo")).thenReturn(token);

        assertSame(token, loginService.login(new LoginRequest("demo", "secret")));
    }

    @Test
    void shouldRejectWrongPassword() {

        givenUser(createUser());

        assertThrows(
                BadCredentialsException.class,
                () -> loginService.login(new LoginRequest("demo", "wrong"))
        );

        verifyNoInteractions(tokenService);
    }

    @Test
    void shouldRejectUnknownUserAsBadCredentials() {

        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThrows(
                BadCredentialsException.class,
                () -> loginService.login(new LoginRequest("ghost", "secret"))
        );

        verifyNoInteractions(tokenService);
    }

    @Test
    void shouldRejectInactiveUser() {

        User user = createUser();
        ReflectionTestUtils.setField(user, "active", false);
        givenUser(user);

        assertThrows(
                DisabledException.class,
                () -> loginService.login(new LoginRequest("demo", "secret"))
        );

        verifyNoInteractions(tokenService);
    }

    private void givenUser(User user) {
        when(userRepository.findByUsername("demo")).thenReturn(Optional.of(user));
    }

    private User createUser() {
        return User.create("demo", passwordEncoder.encode("secret"), UserRole.USER);
    }
}
