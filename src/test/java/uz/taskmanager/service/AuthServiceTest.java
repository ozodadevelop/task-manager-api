package uz.taskmanager.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import uz.taskmanager.dto.AuthResponse;
import uz.taskmanager.dto.RegisterRequest;
import uz.taskmanager.entity.Role;
import uz.taskmanager.entity.User;
import uz.taskmanager.exception.EmailAlreadyExistsException;
import uz.taskmanager.repository.UserRepository;
import uz.taskmanager.security.JwtService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_savesUserWithEncodedPasswordAndUserRole() {
        when(userRepository.existsByEmail("ali@mail.uz")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("HASHED");
        when(jwtService.generateToken("ali@mail.uz", "USER")).thenReturn("jwt-token");

        AuthResponse response = authService.register(new RegisterRequest("Ali", "Ali@Mail.uz", "secret123"));

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        verify(userRepository).save(argThat((User u) ->
                u.getPassword().equals("HASHED")
                        && u.getRole() == Role.USER
                        && u.getEmail().equals("ali@mail.uz")));
    }

    @Test
    void register_throws_whenEmailExists() {
        when(userRepository.existsByEmail("ali@mail.uz")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("Ali", "ali@mail.uz", "secret123")))
                .isInstanceOf(EmailAlreadyExistsException.class);
        verify(userRepository, never()).save(any());
    }
}
