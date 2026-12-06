package dev.brayansantamaria.pulso;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(MonitorSettings.class)
public class PulsoApplication {
    public static void main(String[] args) { SpringApplication.run(PulsoApplication.class, args); }
}
