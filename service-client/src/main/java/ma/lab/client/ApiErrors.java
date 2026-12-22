package ma.lab.client;


import java.util.Map;
import feign.FeignException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.reactive.function.client.WebClientException;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler({RestClientException.class, FeignException.class,
            WebClientException.class, IllegalStateException.class})
    public ResponseEntity<Map<String,String>> unavailable(Exception e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", "Service Voiture indisponible",
                             "type", e.getClass().getSimpleName()));
    }
}
