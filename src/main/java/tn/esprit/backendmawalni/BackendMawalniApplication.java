package tn.esprit.backendmawalni;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class BackendMawalniApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackendMawalniApplication.class, args);
    }

}

