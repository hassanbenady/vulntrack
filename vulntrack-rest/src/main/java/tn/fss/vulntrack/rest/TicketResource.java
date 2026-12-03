package tn.fss.vulntrack.rest;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import tn.fss.vulntrack.business.TicketService;
import tn.fss.vulntrack.model.Ticket;
import tn.fss.vulntrack.model.dto.TicketRequest;

import java.util.List;

/** Ressource REST « tickets » de correction. */
@Path("/tickets")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TicketResource {

    private final TicketService service = new TicketService();

    @GET
    public List<Ticket> list(@QueryParam("findingId") Long findingId, @QueryParam("closed") Boolean closed) {
        return service.list(findingId, closed);
    }

    @POST
    public Response create(TicketRequest request, @Context UriInfo uri) {
        Ticket created = service.create(request);
        return Response.created(uri.getAbsolutePathBuilder().path(String.valueOf(created.getId())).build())
                .entity(created).build();
    }

    @GET
    @Path("{id}")
    public Ticket get(@PathParam("id") long id) {
        return service.get(id);
    }

    @PUT
    @Path("{id}")
    public Ticket update(@PathParam("id") long id, TicketRequest request) {
        return service.update(id, request);
    }

    @DELETE
    @Path("{id}")
    public Response delete(@PathParam("id") long id) {
        service.delete(id);
        return Response.noContent().build();
    }
}
