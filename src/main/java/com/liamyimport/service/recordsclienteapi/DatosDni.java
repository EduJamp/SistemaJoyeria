package com.liamyimport.service.recordsclienteapi;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DatosDni(
        @JsonProperty("success") Boolean exito,
        @JsonProperty("dni") String dni,
        @JsonProperty("nombres") String nombres,
        @JsonProperty("apellidoPaterno") String apellidoPaterno,
        @JsonProperty("apellidoMaterno") String apellidoMaterno
) {}
