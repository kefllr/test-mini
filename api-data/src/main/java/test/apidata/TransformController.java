package test.apidata;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TransformController {

    @Value("${internal.token}")
    private String internalToken;

    @PostMapping("/api/transform")
    public ResponseEntity<?> transform(@RequestHeader(value = "X-Internal-Token", required = false) String headerToken,
                                       @RequestBody TransformRequest request) {
        if (headerToken == null || !headerToken.equals(internalToken)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Forbidden");
        }

        String text = request.getText() == null ? "" : request.getText();
        String transformed = new StringBuilder(text).reverse().toString().toUpperCase();

        return ResponseEntity.ok(new TransformResponse(transformed));
    }
}

