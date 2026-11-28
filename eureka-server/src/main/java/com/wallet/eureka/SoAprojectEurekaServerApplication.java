package com.wallet.eureka;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class SoAprojectEurekaServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(SoAprojectEurekaServerApplication.class, args);
    }

}