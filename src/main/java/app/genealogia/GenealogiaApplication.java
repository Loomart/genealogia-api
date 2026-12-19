package app.genealogia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class GenealogiaApplication {

    public static void main(String[] args) {
        SpringApplication.run(GenealogiaApplication.class, args);
    }
}
