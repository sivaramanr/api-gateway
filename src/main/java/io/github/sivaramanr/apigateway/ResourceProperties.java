package io.github.sivaramanr.apigateway;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "io.github.sivaramanr.apigateway")
@Getter @Setter
public class ResourceProperties {

    private List<Resource> resources;

    @Getter @Setter
    public static class Resource {
        private String id;
        private String method;
        private List<String> roles;
    }

}
