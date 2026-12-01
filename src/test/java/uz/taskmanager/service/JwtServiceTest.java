package uz.taskmanager.service;

import org.junit.jupiter.api.Test;
import uz.taskmanager.security.JwtService;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET = "TeWHEkIFATuZ8ve/nG7BLVWKnQDbzZW+ILjsSYAJbVQ=";

    @Test
    void generatedToken_isValid_andContainsEmail() {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        String token = jwtService.generateToken("ali@mail.uz", "USER");

        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.extractEmail(token)).isEqualTo("ali@mail.uz");
    }

    @Test
    void tamperedToken_isInvalid() {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        String token = jwtService.generateToken("ali@mail.uz", "USER");
        String tampered = token.substring(0, token.length() - 2) + "xx";

        assertThat(jwtService.isTokenValid(tampered)).isFalse();
    }

    @Test
    void expiredToken_isInvalid() {
        JwtService jwtService = new JwtService(SECRET, -1_000); // muddati o'tgan
        String token = jwtService.generateToken("ali@mail.uz", "USER");

        assertThat(jwtService.isTokenValid(token)).isFalse();
    }
}
