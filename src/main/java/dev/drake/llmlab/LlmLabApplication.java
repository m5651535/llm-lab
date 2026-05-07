package dev.drake.llmlab;

import dev.drake.llmlab.config.LlmProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(LlmProperties.class)
public class LlmLabApplication {

	public static void main(String[] args) {
		SpringApplication.run(LlmLabApplication.class, args);
	}

}
