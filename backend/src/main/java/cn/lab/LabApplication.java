package cn.lab;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import io.swagger.v3.oas.annotations.security.*;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import java.util.TimeZone;

@SecurityScheme(name="token", type=SecuritySchemeType.HTTP, scheme="bearer")
@OpenAPIDefinition(security=@SecurityRequirement(name="token"))
@SpringBootApplication(exclude=UserDetailsServiceAutoConfiguration.class)
public class LabApplication {
    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
        SpringApplication.run(LabApplication.class,args);
    }
}
