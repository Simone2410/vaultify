package vaultify.resource;

import jakarta.annotation.security.DenyAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.multipart.FileUpload;
import vaultify.service.TrackService;
import vaultify.service.model.TrackDTO;

import java.util.Map;
import java.util.Optional;

@Path("/api/tracks")
@Produces(MediaType.APPLICATION_JSON)
@DenyAll
public class TrackResource {

    private final TrackService trackService;

    public TrackResource(TrackService trackService) {
        this.trackService = trackService;
    }

    @GET
    @RolesAllowed("user")
    public Response list(@Context SecurityContext sc) {
        String username = sc.getUserPrincipal().getName();
        return Response.ok(trackService.listByUser(username)).build();
    }

    // Upload: il file arriva come multipart/form-data insieme ai campi di testo
    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @RolesAllowed("user")
    public Response upload(@RestForm("file") FileUpload file,
                           @RestForm("title") String title,
                           @RestForm("artist") String artist,
                           @RestForm("album") String album,
                           @Context SecurityContext sc) {
        String username = sc.getUserPrincipal().getName();

        String fileName = file == null ? null : file.fileName();
        long size = file == null ? 0 : file.size();

        Optional<String> errore = trackService.validateFile(fileName, size);
        if (errore.isPresent()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("errore", errore.get()))
                    .build();
        }

        TrackDTO.NewTrackDTO dto = new TrackDTO.NewTrackDTO();
        dto.setTitle(title);
        dto.setArtist(artist);
        dto.setAlbum(album);

        TrackDTO created = trackService.addTrack(username, dto, file.uploadedFile(), fileName);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    // Restituisce l'MP3 di un brano (solo se e' dell'utente loggato)
    @GET
    @Path("/{id}/audio")
    @Produces("audio/mpeg")
    @RolesAllowed("user")
    public Response audio(@PathParam("id") Long id, @Context SecurityContext sc) {
        String username = sc.getUserPrincipal().getName();
        java.nio.file.Path file = trackService.getAudioFile(id, username);

        return Response.ok(file.toFile())
                .header("Cache-Control", "private, max-age=3600")
                .build();
    }

    @DELETE
    @Path("/{id}")
    @RolesAllowed("user")
    public Response delete(@PathParam("id") Long id, @Context SecurityContext sc) {
        String username = sc.getUserPrincipal().getName();
        trackService.deleteTrack(id, username);
        return Response.noContent().build();
    }
}
