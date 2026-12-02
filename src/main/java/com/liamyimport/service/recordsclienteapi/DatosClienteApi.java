package com.liamyimport.service.recordsclienteapi;

import com.fasterxml.jackson.annotation.JsonProperty;

public record DatosClienteApi(
        @JsonProperty("exito") boolean exito,
        @JsonProperty("mensaje") String mensaje,
        @JsonProperty("tipoDocumento") String tipoDocumento,
        @JsonProperty("numeroDocumento") String numeroDocumento,
        @JsonProperty("nombre") String nombre,
        @JsonProperty("apellido") String apellido,
        @JsonProperty("nombreCompleto") String nombreCompleto,
        @JsonProperty("direccion") String direccion,
        @JsonProperty("telefono") String telefono,
        @JsonProperty("estado") String estado,
        @JsonProperty("condicion") String condicion
) {
}
