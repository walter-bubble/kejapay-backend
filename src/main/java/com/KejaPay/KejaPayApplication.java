package com.KejaPay;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.http.HttpMethod;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.web.client.RestClient;
@EnableScheduling
@SpringBootApplication(scanBasePackages = {"com.KejaPay", "com.walter.toolkit.security_starter"})
@EnableJpaRepositories(basePackages = "com.KejaPay.repository")
@EntityScan(basePackages = {"com.KejaPay.model", "com.PaymentKit.config.persistence"})
public class KejaPayApplication {

	public static void main(String[] args) {
		SpringApplication.run(KejaPayApplication.class, args);
	}
    @Bean
    public RestClient.Builder restClientBuilder(){
        return RestClient.builder();
    }

    @Bean
    public WebSecurityCustomizer webSecurityCustomizer() {
        return web -> web.ignoring().requestMatchers(HttpMethod.GET, "/api/units/vacant", "/uploads/**");
    }
}
