package com.example.demo.user;

import com.example.demo.user.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void register_success() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("alice@example.com");
        req.setPassword("secret");
        req.setName("Alice");

        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secret")).thenReturn("hashed-secret");

        User saved = new User();
        saved.setId(1L);
        saved.setEmail("alice@example.com");
        saved.setPassword("hashed-secret");
        saved.setName("Alice");

        when(userRepository.save(any(User.class))).thenReturn(saved);

        User result = userService.register(req);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("alice@example.com", result.getEmail());
        assertEquals("hashed-secret", result.getPassword());
        assertEquals("Alice", result.getName());

        verify(userRepository).findByEmail("alice@example.com");
        verify(passwordEncoder).encode("secret");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_duplicateEmail_throws() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("bob@example.com");
        req.setPassword("pwd");

        User existing = new User();
        existing.setId(2L);
        existing.setEmail("bob@example.com");

        when(userRepository.findByEmail("bob@example.com")).thenReturn(Optional.of(existing));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> userService.register(req));
        assertTrue(ex.getMessage().contains("Email already registered"));

        verify(userRepository).findByEmail("bob@example.com");
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }
}

