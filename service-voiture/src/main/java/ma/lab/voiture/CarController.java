package ma.lab.voiture;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cars")
public class CarController {
    @Value("${lab.delay-ms:20}")
    private long delayMs;

    @GetMapping("/byClient/{clientId}")
    public Car byClient(@PathVariable long clientId) throws InterruptedException {
        if (delayMs > 0) Thread.sleep(delayMs);
        return new Car(10, "Toyota", "Yaris", clientId);
    }
}
