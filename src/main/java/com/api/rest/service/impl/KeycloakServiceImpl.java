package com.api.rest.service.impl;

import com.api.rest.util.KeycloakProvider;
import jakarta.ws.rs.core.Response;
import com.api.rest.service.IKeycloakService;
import com.api.rest.controller.dto.UserDTO;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.OAuth2Constants;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;

//import javax.ws.rs.core.Response;
import java.util.Collections;
import java.util.List;

@Service
@Slf4j
public class KeycloakServiceImpl implements IKeycloakService {
	private final KeycloakProvider keycloakProvider;

    public KeycloakServiceImpl(KeycloakProvider keycloakProvider) {
        this.keycloakProvider = keycloakProvider;
    }
	/**
     * Metodo para listar todos los usuarios de Keycloak
     * @return List<UserRepresentation>
     */
    @Override
    public List<UserRepresentation> findAllUsers() {
        return keycloakProvider.getRealmResource()  // ✅ instancia, no static
                .users()
                .list();
    }
   

    /**
     * Metodo para buscar un usuario por su username
     * @return List<UserRepresentation>
     */
    @Override
    public List<UserRepresentation> searchUserByUsername(String username) {
        return keycloakProvider.getRealmResource()  // ✅ instancia, no static
                .users()
                .searchByUsername(username, true);
    }


    /**
     * Metodo para crear un usuario en keycloak
     * @return String
     */
    @Override
    public String createUser(@NonNull UserDTO userDTO) {
        int status = 0;
        UsersResource userResource = keycloakProvider.getUserResource();
        
        //datos del usuario
        UserRepresentation userRepresentation = new UserRepresentation();
        userRepresentation.setFirstName(userDTO.getFirstName());
        userRepresentation.setLastName(userDTO.getLastName());
        userRepresentation.setEmail(userDTO.getEmail());
        userRepresentation.setUsername(userDTO.getUsername());
        userRepresentation.setEnabled(true);
        userRepresentation.setEmailVerified(true);

        Response response = userResource.create(userRepresentation);

        status = response.getStatus();

        if (status == 201) {//si fue creado correctamente, procedemos a set el password
            String path = response.getLocation().getPath();
            String userId = path.substring(path.lastIndexOf("/") + 1);
            //crear contraseña
            CredentialRepresentation credentialRepresentation = new CredentialRepresentation();
            credentialRepresentation.setTemporary(false);//contraseña no temporal
            credentialRepresentation.setType(OAuth2Constants.PASSWORD);//Es difertente 1:51-----------------------------------------
            credentialRepresentation.setValue(userDTO.getPassword());

            userResource.get(userId).resetPassword(credentialRepresentation);

            RealmResource realmResource = keycloakProvider.getRealmResource();

            List<RoleRepresentation> roleRepresentation = null;
            //Estraemos todos los roles y asignamos los roles
            if (userDTO.getRoles() == null || userDTO.getRoles().isEmpty()) {//caso en que no se asigna
                roleRepresentation = List.of(realmResource.roles().get("user").toRepresentation());//asignamos a todos como rol: user
            } else {//caso en que se especifica que rol asignar
                roleRepresentation = realmResource.roles()
                        .list()
                        .stream()
                        .filter(role -> userDTO.getRoles()
                                .stream()
                                .anyMatch(roleName -> roleName.equalsIgnoreCase(role.getName())))
                        .toList();
            }

            realmResource.users().get(userId).roles().realmLevel().add(roleRepresentation);

            return "User created successfully!!";

        } else if (status == 409) {
            log.error("User exist already!");
            return "User exist already!";
        } else {
            log.error("Error creating user, please contact with the administrator.");
            return "Error creating user, please contact with the administrator.";
        }
    }


    /**
     * Metodo para borrar un usuario en keycloak
     * @return void
     */
    @Override
    public void deleteUser(String userId){
    	keycloakProvider.getUserResource()
                .get(userId)
                .remove();
    }


    /**
     * Metodo para actualizar un usuario en keycloak
     * @return void
     */
    @Override
    public void updateUser(String userId, @NonNull UserDTO userDTO){

        CredentialRepresentation credentialRepresentation = new CredentialRepresentation();
        credentialRepresentation.setTemporary(false);
        credentialRepresentation.setType(OAuth2Constants.PASSWORD);
        credentialRepresentation.setValue(userDTO.getPassword());
        //cambio userRepresentation por user
        UserRepresentation user = new UserRepresentation();
        user.setUsername(userDTO.getUsername());
        user.setFirstName(userDTO.getFirstName());
        user.setLastName(userDTO.getLastName());
        user.setEmail(userDTO.getEmail());
        user.setEnabled(true);
        user.setEmailVerified(true);
        user.setCredentials(Collections.singletonList(credentialRepresentation));
        //user.setCredentials(Collections.singletonList(credentialRepresentation));

        UserResource userResource = keycloakProvider.getUserResource().get(userId);
        userResource.update(user);
    }
}
