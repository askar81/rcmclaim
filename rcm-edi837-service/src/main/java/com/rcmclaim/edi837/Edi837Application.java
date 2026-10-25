package com.rcmclaim.edi837;

import com.rcmclaim.edi837.config.Edi837Properties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(Edi837Properties.class)
public class Edi837Application {
    public static void main(String[] args) {
        SpringApplication.run(Edi837Application.class, args);
    }
}
