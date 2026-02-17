package com.cloudinfra.monitor;

import com.cloudinfra.monitor.config.AppCorsProperties;
import com.cloudinfra.monitor.config.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({JwtProperties.class, AppCorsProperties.class})
public class CloudInfraMonitorApplication {

	public static void main(String[] args) {
		SpringApplication.run(CloudInfraMonitorApplication.class, args);
	}

}
