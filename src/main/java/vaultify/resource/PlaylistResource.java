package vaultify.resource;

import jakarta.annotation.security.DenyAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import vaultify.service.PlaylistService;
import vaultify.service.model.PlaylistDTO;

@Path("/api/playlists")
@Produces(MediaType.APPLICATION_JSON)
@DenyAll
public class PlaylistResource {

    private final PlaylistService playlistService;

    public PlaylistResource(PlaylistService playlistService) {
        this.playlistService = playlistService;
    }

    // Elenco delle playlist dell'utente (senza i brani)
    @GET
    @RolesAllowed("user")
    public Response list(@Context SecurityContext sc) {
        String username = sc.getUserPrincipal().getName();
        return Response.ok(playlistService.listByUser(username)).build();
    }

    // Dettaglio: la playlist con i suoi brani in ordine
    @GET
    @Path("/{id}")
    @RolesAllowed("user")
    public Response get(@PathParam("id") Long id, @Context SecurityContext sc) {
        String username = sc.getUserPrincipal().getName();
        return Response.ok(playlistService.get(id, username)).build();
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed("user")
    public Response create(PlaylistDTO.NewPlaylistDTO dto, @Context SecurityContext sc) {
        String username = sc.getUserPrincipal().getName();
        PlaylistDTO created = playlistService.create(username, dto);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    // Rinomina / cambia descrizione
    @PUT
    @Path("/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed("user")
    public Response update(@PathParam("id") Long id, PlaylistDTO.NewPlaylistDTO dto, @Context SecurityContext sc) {
        String username = sc.getUserPrincipal().getName();
        return Response.ok(playlistService.update(id, username, dto)).build();
    }

    @DELETE
    @Path("/{id}")
    @RolesAllowed("user")
    public Response delete(@PathParam("id") Long id, @Context SecurityContext sc) {
        String username = sc.getUserPrincipal().getName();
        playlistService.delete(id, username);
        return Response.noContent().build();
    }

    // Aggiunge un brano della libreria alla playlist
    @POST
    @Path("/{id}/tracks")
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed("user")
    public Response addTrack(@PathParam("id") Long id, PlaylistDTO.AddTrackDTO dto, @Context SecurityContext sc) {
        String username = sc.getUserPrincipal().getName();
        Long trackId = dto == null ? null : dto.getTrackId();
        return Response.ok(playlistService.addTrack(id, trackId, username)).build();
    }

    // Toglie il brano dalla playlist (il brano resta nella libreria)
    @DELETE
    @Path("/{id}/tracks/{trackId}")
    @RolesAllowed("user")
    public Response removeTrack(@PathParam("id") Long id,
                                @PathParam("trackId") Long trackId,
                                @Context SecurityContext sc) {
        String username = sc.getUserPrincipal().getName();
        playlistService.removeTrack(id, trackId, username);
        return Response.noContent().build();
    }

    // Riordina i brani: body { "trackIds": [3, 1, 2] }
    @PUT
    @Path("/{id}/tracks/order")
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed("user")
    public Response reorder(@PathParam("id") Long id, PlaylistDTO.ReorderDTO dto, @Context SecurityContext sc) {
        String username = sc.getUserPrincipal().getName();
        return Response.ok(playlistService.reorder(id, username, dto)).build();
    }
}