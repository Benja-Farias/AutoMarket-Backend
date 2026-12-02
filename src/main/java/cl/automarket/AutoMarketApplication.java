package cl.automarket;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AutoMarketApplication {
    public static void main(String[] args) {
        SpringApplication.run(AutoMarketApplication.class, args);
    }
}
