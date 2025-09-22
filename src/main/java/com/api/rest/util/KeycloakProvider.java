package com.api.rest.util;

import org.jboss.resteasy.client.jaxrs.internal.ResteasyClientBuilderImpl;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.UsersResource;

import org.springframework.stereotype.Component;
import com.api.rest.config.KeycloakProperties;

@Component
public class KeycloakProvider {
	private final KeycloakProperties properties;

    public KeycloakProvider(KeycloakProperties properties) {
        this.properties = properties;
    }

    private Keycloak getInstance() {
        return KeycloakBuilder.builder()
                .serverUrl(properties.getServerUrl())
                .realm(properties.getRealmMaster()) // usamos master para login admin
                .clientId(properties.getClientId())
                .clientSecret(properties.getClientSecret())
                .username(properties.getUsername())
                .password(properties.getPassword())
                .resteasyClient(new ResteasyClientBuilderImpl()
                        .connectionPoolSize(10)
                        .build())
                .build();
    }

    public RealmResource getRealmResource() {
        return getInstance().realm(properties.getRealmName()); // usamos el realm del proyecto
    }

    public UsersResource getUserResource() {
        return getRealmResource().users();
    }
}
