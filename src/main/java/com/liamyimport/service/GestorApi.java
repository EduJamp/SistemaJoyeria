package com.liamyimport.service;

import com.liamyimport.service.recordsclienteapi.DatosClienteApi;
import com.liamyimport.service.recordsclienteapi.DatosDni;
import com.liamyimport.service.recordsclienteapi.DatosRuc;

public class GestorApi {

    private static final String URL_BASE = "https://dniruc.apisperu.com/api/v1/";
    private static final String TOKEN = "eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9.eyJlbWFpbCI6ImVkdWNhY2VyZXNydWl6MjAwNUBnbWFpbC5jb20iLCJqdGkiOiI0NzAyODQ3MGFmODJiMDAyIn0.7-_E2mI-OjuuLZQl6OMFI8EoNJskWqwySm0pwnZ7pF0";

    private final ConsumoAPI api = new ConsumoAPI();
    private final ConvertirDatos convertirDatos = new ConvertirDatos();

    public DatosClienteApi consultarDocumento(String tipoDocumento, String numeroDocumento) {
        if (tipoDocumento == null || tipoDocumento.isBlank() || numeroDocumento == null || numeroDocumento.isBlank()) {
            return respuestaError(tipoDocumento, numeroDocumento, "Debe ingresar el tipo y número de documento.");
        }

        String tipo = tipoDocumento.trim().toUpperCase();
        String numero = numeroDocumento.trim();

        return switch (tipo) {
            case "DNI" -> consultarDni(numero);
            case "RUC" -> consultarRuc(numero);
            default -> respuestaError(tipo, numero, "Tipo de documento no disponible para autocompletado.");
        };
    }

    public DatosClienteApi consultarDni(String dni) {
        if (!dni.matches("\\d{8}")) {
            return respuestaError("DNI", dni, "El DNI debe contener exactamente 8 dígitos.");
        }

        try {
            String json = api.getData(construirUrl("dni", dni));
            if (json == null || json.isBlank()) {
                return respuestaError("DNI", dni, "No se recibió respuesta del servidor.");
            }

            DatosDni datos = convertirDatos.obtenerDatos(json, DatosDni.class);
            if (datos == null || !Boolean.TRUE.equals(datos.exito()) || datos.nombres() == null) {
                return respuestaError("DNI", dni, "No se encontraron datos para el DNI ingresado.");
            }

            String nombre = limpiar(datos.nombres());
            String apellidos = (limpiar(datos.apellidoPaterno()) + " " + limpiar(datos.apellidoMaterno())).trim();
            String nombreCompleto = (nombre + " " + apellidos).trim();

            return new DatosClienteApi(
                    true,
                    "DNI encontrado",
                    "DNI",
                    dni,
                    nombre,
                    apellidos,
                    nombreCompleto,
                    "",
                    "",
                    "ACTIVO",
                    "HABIDO"
            );
        } catch (Exception e) {
            System.err.println("Error técnico al consultar DNI (" + dni + "): " + e.getMessage());
            return respuestaError("DNI", dni, "No se pudo consultar el DNI.");
        }
    }

    public DatosClienteApi consultarRuc(String ruc) {
        if (!ruc.matches("\\d{11}")) {
            return respuestaError("RUC", ruc, "El RUC debe contener exactamente 11 dígitos.");
        }

        try {
            String json = api.getData(construirUrl("ruc", ruc));
            if (json == null || json.isBlank()) {
                return respuestaError("RUC", ruc, "No se recibió respuesta del servidor.");
            }

            DatosRuc datos = convertirDatos.obtenerDatos(json, DatosRuc.class);
            if (datos == null || datos.razonSocial() == null || datos.razonSocial().isBlank()) {
                return respuestaError("RUC", ruc, "No se encontraron datos para el RUC ingresado.");
            }

            String razonSocial = limpiar(datos.razonSocial());
            String direccion = limpiar(datos.direccion());
            String telefono = (datos.telefonos() != null && !datos.telefonos().isEmpty())
                    ? limpiar(datos.telefonos().get(0))
                    : "";

            return new DatosClienteApi(
                    true,
                    "RUC encontrado",
                    "RUC",
                    ruc,
                    razonSocial,
                    "",
                    razonSocial,
                    direccion,
                    telefono,
                    limpiar(datos.estado()),
                    limpiar(datos.condicion())
            );
        } catch (Exception e) {
            System.err.println("Error técnico al consultar RUC (" + ruc + "): " + e.getMessage());
            return respuestaError("RUC", ruc, "No se pudo consultar el RUC.");
        }
    }

    private String construirUrl(String endpoint, String numero) {
        return URL_BASE + endpoint + "/" + numero + "?token=" + TOKEN;
    }

    private String limpiar(String valor) {
        return valor != null ? valor.trim() : "";
    }

    private DatosClienteApi respuestaError(String tipoDocumento, String numeroDocumento, String mensaje) {
        return new DatosClienteApi(
                false,
                mensaje,
                limpiar(tipoDocumento),
                limpiar(numeroDocumento),
                "",
                "",
                "",
                "",
                "",
                "",
                ""
        );
    }
}