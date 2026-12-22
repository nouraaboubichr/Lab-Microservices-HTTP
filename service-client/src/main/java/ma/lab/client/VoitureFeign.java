package ma.lab.client;


import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "SERVICE-VOITURE", url = "${lab.feign-url:}")
public interface VoitureFeign {
    @GetMapping("/api/cars/byClient/{id}")
    Car byClient(@PathVariable("id") long id);
}
