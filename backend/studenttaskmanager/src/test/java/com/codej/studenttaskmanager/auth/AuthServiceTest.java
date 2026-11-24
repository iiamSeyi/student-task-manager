package com.codej.studenttaskmanager.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.codej.studenttaskmanager.common.ConflictException;
import com.codej.studenttaskmanager.common.UnauthorizedException;
import com.codej.studenttaskmanager.user.User;
import com.codej.studenttaskmanager.user.UserDto;
import com.codej.studenttaskmanager.user.UserRepository;

class AuthServiceTest {

    private final UserRepository repo = mock(UserRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtService jwt = mock(JwtService.class);
    private AuthService service;

    @BeforeEach
    void setUp() {
        when(jwt.issue(any())).thenReturn("tok");
        service = new AuthService(repo, encoder, jwt, Clock.systemUTC());
    }

    @Test
    void registerLowercasesEmailHashesPasswordAndReturnsToken() {
        when(repo.existsByEmail("a@b.com")).thenReturn(false);
        when(repo.save(any())).thenAnswer(i -> {
            User u = i.getArgument(0);
            u.setId("u1");
            return u;
        });
        AuthResponse r = service.register(new RegisterRequest("Ada", "A@B.com", "password123"));
        assertThat(r.token()).isEqualTo("tok");
        assertThat(r.user()).isEqualTo(new UserDto("u1", "Ada", "a@b.com"));
        verify(repo).save(argThat(u -> encoder.matches("password123", u.getPasswordHash())));
    }

    @Test
    void registerDuplicateEmailIsConflict() {
        when(repo.existsByEmail("a@b.com")).thenReturn(true);
        assertThatThrownBy(() -> service.register(new RegisterRequest("Ada", "a@b.com", "password123")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void registerRaceOnUniqueIndexIsConflict() {
        when(repo.existsByEmail(any())).thenReturn(false);
        when(repo.save(any())).thenThrow(new DuplicateKeyException("dup"));
        assertThatThrownBy(() -> service.register(new RegisterRequest("Ada", "a@b.com", "password123")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void loginSucceedsWithCorrectPassword() {
        User u = new User();
        u.setId("u1");
        u.setName("Ada");
        u.setEmail("a@b.com");
        u.setPasswordHash(encoder.encode("password123"));
        when(repo.findByEmail("a@b.com")).thenReturn(Optional.of(u));
        AuthResponse r = service.login(new LoginRequest(" A@B.com ", "password123"));
        assertThat(r.token()).isEqualTo("tok");
        assertThat(r.user().id()).isEqualTo("u1");
    }

    @Test
    void loginWrongPasswordAndUnknownEmailGiveSameMessage() {
        User u = new User();
        u.setEmail("a@b.com");
        u.setPasswordHash(encoder.encode("password123"));
        when(repo.findByEmail("a@b.com")).thenReturn(Optional.of(u));
        when(repo.findByEmail("x@b.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.login(new LoginRequest("a@b.com", "wrongpass")))
                .isInstanceOf(UnauthorizedException.class).hasMessage("Invalid email or password");
        assertThatThrownBy(() -> service.login(new LoginRequest("x@b.com", "password123")))
                .isInstanceOf(UnauthorizedException.class).hasMessage("Invalid email or password");
    }
}
