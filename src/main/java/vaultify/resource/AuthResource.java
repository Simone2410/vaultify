package vaultify.resource;

import jakarta.annotation.security.DenyAll;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import vaultify.service.UserService;
import vaultify.service.model.UserDTO;

import java.util.Map;
import java.util.Optional;

@Path("/api/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@DenyAll
public class AuthResource {

    private final UserService userService;

    public AuthResource(UserService userService) {
        this.userService = userService;
    }

    @POST
    @Path("/register")
    @PermitAll
    public Response register(UserDTO.RegisterDTO dto) {
        Optional<String> errore = userService.register(dto);

        if (errore.isPresent()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("errore", errore.get()))
                    .build();
        }

        return Response.status(Response.Status.CREATED)
                .entity(Map.of("messaggio", "Registrazione completata"))
                .build();
    }

    @POST
    @Path("/login")
    @PermitAll
    public Response login(UserDTO.LoginDTO dto) {
        Optional<UserDTO.TokenDTO> token = userService.login(dto);

        if (token.isEmpty()) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(Map.of("errore", "Credenziali non valide"))
                    .build();
        }

        return Response.ok(token.get()).build();
    }

    @GET
    @Path("/me")
    @RolesAllowed("user")
    public Response me(@Context SecurityContext sc) {
        String username = sc.getUserPrincipal().getName();
        return Response.ok(userService.getByUsername(username)).build();
    }
}