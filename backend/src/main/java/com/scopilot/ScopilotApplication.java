package com.scopilot;

import com.scopilot.config.DotEnvLoader;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class ScopilotApplication {

    public static void main(String[] args) {
        DotEnvLoader.applyToSystemProperties();
        SpringApplication.run(ScopilotApplication.class, args);
    }
}
