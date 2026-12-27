package tn.esprit.annonces.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

@Component
@RefreshScope
public class DemoConfigProperties {

    @Value("${smartcampus.demo.message:Configuration locale par défaut}")
    private String message;

    public String getMessage() {
        return message;
    }
}
