package com.omnichannel.notification.config;

import com.omnichannel.common.web.OpenApiSecurity;
import io.swagger.v3.oas.models.OpenAPI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String API_TITLE = "Notification Service API";
    private static final String API_VERSION = "v1";

    @Bean
    OpenAPI openAPI(
            @Value("${app.security.oauth2.token-url}") String tokenUrl,
            @Value("${app.openapi.server-url:}") String serverUrl
    ) {
        return OpenApiSecurity.oauth2PasswordBearer(API_TITLE, API_VERSION, tokenUrl, serverUrl);
    }
}
