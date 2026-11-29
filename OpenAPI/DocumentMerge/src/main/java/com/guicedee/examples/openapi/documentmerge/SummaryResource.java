package com.guicedee.examples.openapi.documentmerge;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/summary")
public class SummaryResource {
    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public String summary() {
        return "Local API alongside the registered peer documents";
    }
}
