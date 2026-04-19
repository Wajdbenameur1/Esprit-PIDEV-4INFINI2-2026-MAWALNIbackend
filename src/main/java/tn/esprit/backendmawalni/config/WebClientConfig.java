package tn.esprit.backendmawalni.config;

// ====================================================================
//  LOCALISATION :
//  src/main/java/tn/esprit/backendmawalni/config/WebClientConfig.java
//
//  POURQUOI CE FICHIER ?
//  RiskPredictionAIService utilise WebClient.Builder (injecté par @RequiredArgsConstructor).
//  Spring Boot auto-configure un WebClient.Builder si spring-boot-starter-webflux
//  est dans le pom.xml. Ce bean le rend explicitement disponible.
//
//  PRÉREQUIS pom.xml :
//  <dependency>
//      <groupId>org.springframework.boot</groupId>
//      <artifactId>spring-boot-starter-webflux</artifactId>
//  </dependency>
// ====================================================================

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }
}