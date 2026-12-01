package com.liamyimport.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.liamyimport.facade.ClienteFacade;
import com.liamyimport.facade.interfaces.IClienteFacade;
import com.liamyimport.model.Usuario;
import com.liamyimport.model.dto.ClienteDTO;
import com.liamyimport.service.GestorApi;
import com.liamyimport.service.recordsclienteapi.DatosClienteApi;
import com.liamyimport.util.enums.State;
import com.liamyimport.util.enums.TypeIdentityDocument;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@WebServlet("/svcliente")
public class SvCliente extends HttpServlet {

    private final IClienteFacade clienteFacade = new ClienteFacade();
    private final GestorApi gestorApi = new GestorApi();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // ENDPOINT JSON PARA AUTOCOMPLETAR DNI / RUC DESDE LA VISTA
        String accion = request.getParameter("accion");
        if ("consultarApi".equalsIgnoreCase(accion)) {
            consultarDocumentoApi(request, response);
            return;
        }

        request.setAttribute("vistaActiva", "clientes");

        // LÓGICA DE BÚSQUEDA Y LISTADO
        String criterio = request.getParameter("criterio");
        List<ClienteDTO> listaClientes;

        if (criterio != null && !criterio.trim().isEmpty()) {
            ClienteDTO dtoBusqueda = new ClienteDTO();
            dtoBusqueda.setNombre(criterio); // El facade busca por el nombre en el DTO
            listaClientes = clienteFacade.searchCliente(dtoBusqueda);
        } else {
            listaClientes = clienteFacade.getClientes();
        }

        // Se envía la lista real de la base de datos
        request.setAttribute("clientes", listaClientes);

        HttpSession session = request.getSession(false);
        String vistaDestino = "index.jsp";

        if (session != null && session.getAttribute("usuarioLogueado") != null) {
            Usuario userLogueado = (Usuario) session.getAttribute("usuarioLogueado");

            switch (userLogueado.getRol()) {
                case ADMINISTRADOR:
                    vistaDestino = "view/admin_vista.jsp";
                    break;
                case VENDEDOR:
                    vistaDestino = "view/vendedor_vista.jsp";
                    break;
                case CAJERO:
                    vistaDestino = "view/cajero_vista.jsp";
                    break;
            }

            request.getRequestDispatcher(vistaDestino).forward(request, response);
        } else {
            response.sendRedirect(vistaDestino);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        String accion = request.getParameter("accion");

        if (accion != null) {
            switch (accion) {
                case "crear":
                    crearCliente(request);
                    break;
                case "actualizar":
                    actualizarCliente(request);
                    break;
                case "eliminar":
                    eliminarCliente(request);
                    break;
            }
        }

        response.sendRedirect("svcliente");
    }

    private void consultarDocumentoApi(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String tipoDocumento = request.getParameter("tipo");
        String numeroDocumento = request.getParameter("numero");

        DatosClienteApi resultado = gestorApi.consultarDocumento(tipoDocumento, numeroDocumento);
        response.getWriter().write(objectMapper.writeValueAsString(resultado));
    }

    private void crearCliente(HttpServletRequest request) {
        ClienteDTO dto = extraerDatosDelRequest(request);
        clienteFacade.createCliente(dto);
    }

    private void actualizarCliente(HttpServletRequest request) {
        ClienteDTO dto = extraerDatosDelRequest(request);

        if (request.getParameter("id") != null && !request.getParameter("id").isEmpty()) {
            dto.setId_cliente(Integer.parseInt(request.getParameter("id")));
        }

        clienteFacade.modifyCliente(dto);
    }

    private void eliminarCliente(HttpServletRequest request) {
        if (request.getParameter("id") != null && !request.getParameter("id").isEmpty()) {
            int id = Integer.parseInt(request.getParameter("id"));
            clienteFacade.deleteCliente(id);
        }
    }

    private ClienteDTO extraerDatosDelRequest(HttpServletRequest request) {
        String tipoCliente = request.getParameter("tipoCliente");
        String tipoDocStr = request.getParameter("tipoDocumento");

        String numeroDocumento = request.getParameter("numeroDocumento");
        numeroDocumento = (numeroDocumento != null && !numeroDocumento.trim().isEmpty())
                ? numeroDocumento.trim()
                : "";

        String telefono = request.getParameter("telefono");
        telefono = (telefono != null && !telefono.trim().isEmpty())
                ? telefono.trim()
                : null;

        String correo = request.getParameter("correo");
        correo = (correo != null && !correo.trim().isEmpty()) ? correo.trim() : null;

        String direccion = request.getParameter("direccion");
        direccion = (direccion != null && !direccion.trim().isEmpty()) ? direccion.trim() : null;

        // Si la API ya envió nombre y apellido separados en los inputs ocultos, se respetan tal cual
        String nombreParam = request.getParameter("nombre");
        String apellidoParam = request.getParameter("apellido");

        String nombre = nombreParam != null ? nombreParam.trim() : "";
        String apellido = apellidoParam != null ? apellidoParam.trim() : "";

        // Respaldo: si no llegó apellido separado (ej. ingreso manual) y es persona natural, se separa
        boolean esNatural = tipoCliente != null && tipoCliente.toLowerCase().contains("natural");
        if (apellido.isEmpty() && esNatural && nombre.contains(" ")) {
            int primerEspacio = nombre.indexOf(" ");
            apellido = nombre.substring(primerEspacio + 1).trim();
            nombre = nombre.substring(0, primerEspacio).trim();
        }

        TypeIdentityDocument tipoDocumento = TypeIdentityDocument.DNI;
        if (tipoDocStr != null) {
            if (tipoDocStr.equalsIgnoreCase("RUC")) {
                tipoDocumento = TypeIdentityDocument.RUC;
            } else if (tipoDocStr.equalsIgnoreCase("CE") || tipoDocStr.equalsIgnoreCase("Carné de extranjería")) {
                tipoDocumento = TypeIdentityDocument.CE;
            }
        }

        LocalDate fechaNac = LocalDate.now();
        String fechaNacStr = request.getParameter("fechaNacimiento");
        if (fechaNacStr != null && !fechaNacStr.trim().isEmpty()) {
            fechaNac = LocalDate.parse(fechaNacStr.trim());
        }

        State estado = State.activo;
        String estadoStr = request.getParameter("estado");
        if (estadoStr != null && estadoStr.equalsIgnoreCase("INACTIVO")) {
            estado = State.inactivo;
        }

        ClienteDTO dto = new ClienteDTO();
        dto.setNombre(nombre);
        dto.setApellido(apellido);
        dto.setTipoDocumento(tipoDocumento);
        dto.setNumeroDocumento(numeroDocumento);
        dto.setTelefono(telefono);
        dto.setDireccion(direccion);
        dto.setFechaNacimiento(fechaNac);
        dto.setEmail(correo);
        dto.setTipoCliente(tipoCliente);
        dto.setEstado(estado);

        return dto;
    }
}