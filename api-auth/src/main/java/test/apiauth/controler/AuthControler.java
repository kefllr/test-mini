package test.apiauth.controler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import test.apiauth.model.User;
import test.apiauth.repository.UserRepository;
import test.apiauth.security.JwtUtils;

import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthControler {
    private static final Logger log = LoggerFactory.getLogger(AuthControler.class);
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtUtils jwtUtils;

    public AuthControler(UserRepository userRepository, JwtUtils jwtUtils) {
        this.userRepository = userRepository;
        this.jwtUtils = jwtUtils;
    }

    @PostMapping("/register")
    public ResponseEntity<String> registerUser(@RequestBody(required = false) RegisterRequest signUpRequest) {
        if (signUpRequest == null || signUpRequest.getEmail() == null || signUpRequest.getEmail().isBlank()) {
            return ResponseEntity.badRequest().body("Потрібні email та pass у JSON (наприклад: {\"email\":\"...\", \"pass\":\"...\"})");
        }
        if (signUpRequest.getPass() == null || signUpRequest.getPass().isBlank()) {
            return ResponseEntity.badRequest().body("Поле pass обов'язкове");
        }
        if (userRepository.findByEmail(signUpRequest.getEmail()).isPresent()) {
            return ResponseEntity.badRequest().body("Користувач з таким email вже існує");
        }
        try {
            User user = new User();
            user.setEmail(signUpRequest.getEmail().trim());
            user.setPassHash(encoder.encode(signUpRequest.getPass()));
            userRepository.save(user);
            return ResponseEntity.status(201).body("Користувач зареєстрований");
        } catch (Exception e) {
            log.error("Помилка при реєстрації", e);
            return ResponseEntity.status(500).body("Помилка сервера (перевір підключення до БД та логи): " + e.getMessage());
        }
    }

    @PostMapping("/login")
    public ResponseEntity<String> loginUser(@RequestBody(required = false) LoginRequest loginRequest) {
        if (loginRequest == null || loginRequest.getEmail() == null || loginRequest.getEmail().isBlank()) {
            return ResponseEntity.badRequest().body("Потрібні email та pass у JSON");
        }
        if (loginRequest.getPass() == null || loginRequest.getPass().isBlank()) {
            return ResponseEntity.badRequest().body("Поле pass обов'язкове");
        }
        Optional<User> optUser = userRepository.findByEmail(loginRequest.getEmail());
        if (optUser.isEmpty()) {
            return ResponseEntity.badRequest().body("Користувача з таким email не існує");
        }
        User user = optUser.get();
        if (!encoder.matches(loginRequest.getPass(), user.getPassHash())) {
            return ResponseEntity.status(401).body("Невірний пароль");
        }
        try {
            String token = jwtUtils.generateJwtToken(user);
            return ResponseEntity.ok("{\"token\":\"" + token + "\"}");
        } catch (Exception e) {
            log.error("Помилка при логіні", e);
            return ResponseEntity.status(500).body("Помилка сервера при генерації токена: " + e.getMessage());
        }
    }

}