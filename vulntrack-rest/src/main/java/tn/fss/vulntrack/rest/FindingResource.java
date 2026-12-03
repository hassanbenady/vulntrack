package tn.fss.vulntrack.rest;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import tn.fss.vulntrack.business.FindingService;
import tn.fss.vulntrack.model.Finding;
import tn.fss.vulntrack.model.dto.FindingRequest;
import tn.fss.vulntrack.model.dto.StatusChange;

import java.util.List;

/** Ressource REST « constats » (une vulnérabilité sur un actif). */
@Path("/findings")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class FindingResource {

    private final FindingService service = new FindingService();

    @GET
    public List<Finding> list(@QueryParam("assetId") Long assetId, @QueryParam("status") String status) {
        return service.list(assetId, status);
    }

    @POST
    public Response create(FindingRequest request, @Context UriInfo uri) {
        Finding created = service.create(request);
        return Response.created(uri.getAbsolutePathBuilder().path(String.valueOf(created.getId())).build())
                .entity(created).build();
    }

    @GET
    @Path("{id}")
    public Finding get(@PathParam("id") long id) {
        return service.get(id);
    }

    @PUT
    @Path("{id}")
    public Finding update(@PathParam("id") long id, FindingRequest request) {
        return service.update(id, request);
    }

    /** Modification partielle : seul le statut change. */
    @PATCH
    @Path("{id}/status")
    public Finding changeStatus(@PathParam("id") long id, StatusChange change) {
        return service.changeStatus(id, change == null ? null : change.getStatus());
    }

    @DELETE
    @Path("{id}")
    public Response delete(@PathParam("id") long id) {
        service.delete(id);
        return Response.noContent().build();
    }
}
