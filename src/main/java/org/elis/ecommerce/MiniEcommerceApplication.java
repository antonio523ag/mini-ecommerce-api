package org.elis.ecommerce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MiniEcommerceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MiniEcommerceApplication.class, args);
    }
}
