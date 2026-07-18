package com.medical.health;

import com.medical.health.dto.LoginRequest;
import com.medical.health.dto.RegisterRequest;
import com.medical.health.entity.Role;
import com.medical.health.entity.User;
import com.medical.health.repository.RefreshTokenRepository;
import com.medical.health.repository.RoleRepository;
import com.medical.health.repository.UserRepository;
import com.medical.health.security.JwtService;
import com.medical.health.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void registerShouldCreateUserAndToken() {
        RegisterRequest request = new RegisterRequest("john", "john@example.com", "password123", "John", "Doe");
        Role patientRole = new Role();
        patientRole.setName("PATIENT");

        when(userRepository.existsByUsername(any())).thenReturn(false);
        when(userRepository.existsByEmail(any())).thenReturn(false);
        when(roleRepository.findByName("PATIENT")).thenReturn(Optional.of(patientRole));
        when(passwordEncoder.encode(any())).thenReturn("encoded");
        when(jwtService.generateAccessToken(any())).thenReturn("token");

        var response = authService.register(request);

        assertNotNull(response);
        assertEquals("token", response.accessToken());
    }

    @Test
    void loginShouldAuthenticateExistingUser() {
        User user = new User();
        user.setUsername("john");
        user.setPasswordHash("encoded");
        user.setRoles(Set.of(new Role()));

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "encoded")).thenReturn(true);
        when(jwtService.generateAccessToken("john")).thenReturn("token");

        var response = authService.login(new LoginRequest("john", "password123"));

        assertNotNull(response);
        assertEquals("token", response.accessToken());
    }
}
