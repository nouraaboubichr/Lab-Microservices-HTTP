package ma.lab.client;


import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.reactive.function.client.WebClient;

@Service
public class CarService {
    private final RestTemplate restTemplate;
    private final VoitureFeign feign;
    private final WebClient webClient;
    private final String carUrl;

    public CarService(RestTemplate restTemplate, VoitureFeign feign,
                      WebClient.Builder builder, @Value("${lab.car-url}") String carUrl) {
        this.restTemplate = restTemplate;
        this.feign = feign;
        this.carUrl = carUrl;
        this.webClient = builder.baseUrl(carUrl).build();
    }
    public Car rest(long id) {
        return restTemplate.getForObject(carUrl + "/api/cars/byClient/{id}", Car.class, id);
    }
    public Car feign(long id) { return feign.byClient(id); }
    public Car webclient(long id) {
        return webClient.get().uri("/api/cars/byClient/{id}", id)
                .retrieve().bodyToMono(Car.class).block(Duration.ofSeconds(4));
    }
}
