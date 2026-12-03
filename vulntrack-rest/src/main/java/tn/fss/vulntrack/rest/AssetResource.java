package tn.fss.vulntrack.rest;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import tn.fss.vulntrack.business.AssetService;
import tn.fss.vulntrack.model.Asset;
import tn.fss.vulntrack.model.Finding;

import java.util.List;

/** Ressource REST « actifs » : GET, POST, PUT, DELETE et sous-ressource /assets/{id}/findings. */
@Path("/assets")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AssetResource {

    private final AssetService service = new AssetService();

    @GET
    public List<Asset> list(@QueryParam("criticality") String criticality, @QueryParam("q") String q) {
        return service.list(criticality, q);
    }

    @POST
    public Response create(Asset asset, @Context UriInfo uri) {
        Asset created = service.create(asset);
        return Response.created(uri.getAbsolutePathBuilder().path(String.valueOf(created.getId())).build())
                .entity(created).build();
    }

    @GET
    @Path("{id}")
    public Asset get(@PathParam("id") long id) {
        return service.get(id);
    }

    @PUT
    @Path("{id}")
    public Asset update(@PathParam("id") long id, Asset asset) {
        return service.update(id, asset);
    }

    @DELETE
    @Path("{id}")
    public Response delete(@PathParam("id") long id) {
        service.delete(id);
        return Response.noContent().build();
    }

    @GET
    @Path("{id}/findings")
    public List<Finding> findings(@PathParam("id") long id) {
        return service.findings(id);
    }
}
