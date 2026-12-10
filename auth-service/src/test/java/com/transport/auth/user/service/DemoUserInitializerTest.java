package com.transport.auth.user.service;

import com.transport.auth.user.model.User;
import com.transport.auth.user.model.UserRole;
import com.transport.auth.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemoUserInitializerTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Mock
    private UserRepository userRepository;

    @Test
    void shouldCreateActiveDemoUserWithHashedPassword() {

        initializer("demo", "demo-local-only").run(new DefaultApplicationArguments());

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals("demo", saved.getValue().getUsername());
        assertEquals(UserRole.USER, saved.getValue().getRole());
        assertTrue(saved.getValue().isActive());
        assertNotEquals("demo-local-only", saved.getValue().getPasswordHash());
        assertTrue(passwordEncoder.matches("demo-local-only", saved.getValue().getPasswordHash()));
    }

    @Test
    void shouldNotDuplicateExistingUser() {

        when(userRepository.existsByUsername("demo")).thenReturn(true);

        initializer("demo", "demo-local-only").run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any());
    }

    @ParameterizedTest
    @CsvSource({
            "'', secret",
            "demo, ''",
            "'  ', secret"
    })
    void shouldRejectBlankCredentials(String username, String password) {

        DemoUserInitializer initializer = initializer(username, password);

        assertThrows(IllegalStateException.class, () -> initializer.run(new DefaultApplicationArguments()));

        verifyNoInteractions(userRepository);
    }

    private DemoUserInitializer initializer(String username, String password) {
        return new DemoUserInitializer(userRepository, passwordEncoder, username, password);
    }
}
