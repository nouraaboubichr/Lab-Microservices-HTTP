package ma.lab.client;


import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/clients")
public class ClientController {
    private final CarService service;
    public ClientController(CarService service) { this.service = service; }

    @GetMapping("/{id}/car/rest")
    public Car rest(@PathVariable long id) { return service.rest(id); }
    @GetMapping("/{id}/car/feign")
    public Car feign(@PathVariable long id) { return service.feign(id); }
    @GetMapping("/{id}/car/webclient")
    public Car webclient(@PathVariable long id) { return service.webclient(id); }
}
