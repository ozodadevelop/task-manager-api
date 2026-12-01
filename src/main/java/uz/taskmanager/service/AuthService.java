package uz.taskmanager.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.taskmanager.dto.AuthResponse;
import uz.taskmanager.dto.LoginRequest;
import uz.taskmanager.dto.RegisterRequest;
import uz.taskmanager.entity.Role;
import uz.taskmanager.entity.User;
import uz.taskmanager.exception.EmailAlreadyExistsException;
import uz.taskmanager.exception.ResourceNotFoundException;
import uz.taskmanager.repository.UserRepository;
import uz.taskmanager.security.JwtService;

@Service
@RequiredArgsConstructor // final maydonlar uchun constructor -> constructor injection
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(email);
        }

        User user = User.builder()
                .fullName(request.fullName())
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .build();
        userRepository.save(user);

        return AuthResponse.bearer(jwtService.generateToken(user.getEmail(), user.getRole().name()));
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().toLowerCase();
        // Parol noto'g'ri bo'lsa BadCredentialsException otadi -> 401
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User topilmadi"));

        return AuthResponse.bearer(jwtService.generateToken(user.getEmail(), user.getRole().name()));
    }
}
