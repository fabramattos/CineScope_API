package br.com.cinescope.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients(basePackages = "br.com.cinescope.api.client.api")
public class CineScopeApplication {

    static void main(String[] args) {
        SpringApplication.run(CineScopeApplication.class, args);
    }
}
