package ma.lab.client;


import java.time.Duration;
import io.netty.channel.ChannelOption;
import reactor.netty.http.client.HttpClient;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class HttpConfig {
    private RestTemplate rest() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(3000);
        return new RestTemplate(factory);
    }

    private WebClient.Builder web() {
        var http = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 2000)
                .responseTimeout(Duration.ofSeconds(3));
        return WebClient.builder().clientConnector(new ReactorClientHttpConnector(http));
    }

    @Bean @LoadBalanced @Profile("!fixed")
    public RestTemplate balancedRestTemplate() { return rest(); }
    @Bean @LoadBalanced @Profile("!fixed")
    public WebClient.Builder balancedWebClient() { return web(); }
    @Bean @Profile("fixed")
    public RestTemplate fixedRestTemplate() { return rest(); }
    @Bean @Profile("fixed")
    public WebClient.Builder fixedWebClient() { return web(); }
}
