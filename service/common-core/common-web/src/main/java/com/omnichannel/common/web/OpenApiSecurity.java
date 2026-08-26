package com.omnichannel.common.web;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

public final class OpenApiSecurity {

    private static final String SECURITY_SCHEME_NAME = "keycloak";
    private static final String OPENID_SCOPE = "openid";
    private static final String OPENID_DESCRIPTION = "OpenID Connect access";

    private OpenApiSecurity() {
    }

    public static OpenAPI oauth2PasswordBearer(String title, String version, String tokenUrl) {
        SecurityScheme keycloakScheme = new SecurityScheme()
                .type(SecurityScheme.Type.OAUTH2)
                .flows(new OAuthFlows()
                        .password(new OAuthFlow()
                                .tokenUrl(tokenUrl)
                                .scopes(new Scopes().addString(OPENID_SCOPE, OPENID_DESCRIPTION))));

        return new OpenAPI()
                .info(new Info().title(title).version(version))
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME_NAME, keycloakScheme))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));
    }
}
