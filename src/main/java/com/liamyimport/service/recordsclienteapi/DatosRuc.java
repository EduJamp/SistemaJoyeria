package com.liamyimport.service.recordsclienteapi;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DatosRuc(
        @JsonProperty("ruc") String ruc,
        @JsonProperty("razonSocial") String razonSocial,
        @JsonProperty("nombreComercial") String nombreComercial,
        @JsonProperty("telefonos") List<String> telefonos,
        @JsonProperty("estado") String estado,
        @JsonProperty("condicion") String condicion,
        @JsonProperty("direccion") String direccion,
        @JsonProperty("departamento") String departamento,
        @JsonProperty("provincia") String provincia,
        @JsonProperty("distrito") String distrito
) {}
