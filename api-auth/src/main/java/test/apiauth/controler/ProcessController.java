package test.apiauth.controler;

import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;
import test.apiauth.model.ProcessingLog;
import test.apiauth.model.User;
import test.apiauth.repository.ProcessingLogRepository;
import test.apiauth.repository.UserRepository;
import test.apiauth.security.JwtUtils;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
public class ProcessController {

    private final JwtUtils jwtUtils;
    private final UserRepository userRepository;
    private final ProcessingLogRepository processingLogRepository;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${internal.token}")
    private String internalToken;

    public ProcessController(JwtUtils jwtUtils,
                             UserRepository userRepository,
                             ProcessingLogRepository processingLogRepository) {
        this.jwtUtils = jwtUtils;
        this.userRepository = userRepository;
        this.processingLogRepository = processingLogRepository;
    }

    @PostMapping("/api/process")
    public ResponseEntity<?> process(@RequestHeader(value = "Authorization", required = false) String authHeader,
                                     @RequestBody ProcessRequest request) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7);
        UUID userId;
        try {
            Claims claims = jwtUtils.parseClaims(token);
            userId = UUID.fromString(claims.getId());
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");
        }

        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("User not found");
        }

        // Call data-api
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Internal-Token", internalToken);

        HttpEntity<Map<String, String>> entity =
                new HttpEntity<>(Map.of("text", request.getText()), headers);

        ResponseEntity<TransformResponse> response =
                restTemplate.postForEntity("http://api-data:8081/api/transform", entity, TransformResponse.class);

        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body("Failed to process text");
        }

        String result = response.getBody().getResult();

        ProcessingLog log = new ProcessingLog();
        log.setUser(userOpt.get());
        log.setInputText(request.getText());
        log.setOutputText(result);
        processingLogRepository.save(log);

        return ResponseEntity.ok(new ProcessResponse(result));
    }
}

