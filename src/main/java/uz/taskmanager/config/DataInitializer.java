package uz.taskmanager.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import uz.taskmanager.entity.Role;
import uz.taskmanager.entity.User;
import uz.taskmanager.repository.UserRepository;

/**
 * Ilova ishga tushganda bir marta ishlaydi va ADMIN user mavjudligini ta'minlaydi.
 * (Register orqali faqat USER yaratiladi - aks holda har kim o'zini admin qilib olardi.)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        if (userRepository.existsByEmail(adminEmail)) {
            return;
        }
        userRepository.save(User.builder()
                .fullName("Administrator")
                .email(adminEmail)
                .password(passwordEncoder.encode(adminPassword))
                .role(Role.ADMIN)
                .build());
        log.info("ADMIN user yaratildi: {}", adminEmail);
    }
}
