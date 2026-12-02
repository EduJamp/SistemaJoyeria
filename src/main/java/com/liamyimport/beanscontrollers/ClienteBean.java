package com.liamyimport.beanscontrollers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.liamyimport.facade.ClienteFacade;
import com.liamyimport.facade.interfaces.IClienteFacade;
import com.liamyimport.model.Usuario;
import com.liamyimport.model.dto.ClienteDTO;
import com.liamyimport.service.GestorApi;
import com.liamyimport.service.recordsclienteapi.DatosClienteApi;
import com.liamyimport.util.enums.State;
import com.liamyimport.util.enums.TypeIdentityDocument;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;
import org.primefaces.PrimeFaces;

import java.io.IOException;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Named("clienteBean")
@ViewScoped
public class ClienteBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private transient IClienteFacade clienteFacade;
    private transient GestorApi gestorApi;
    private transient ObjectMapper objectMapper;

    private List<ClienteDTO> clientes;
    private String criterio;
    private String vistaActiva = "clientes";

    // Campos del formulario de Cliente
    private int id;
    private String tipoCliente;
    private String tipoDocumento = "DNI";
    private String numeroDocumento;
    private String nombre;
    private String apellido;
    private String telefono;
    private String correo;
    private String direccion;
    private LocalDate fechaNacimiento;
    private String estado = "ACTIVO";

    // Respuesta JSON de la consulta DNI / RUC
    private String resultadoApiJson;

    @PostConstruct
    public void init() {
        clienteFacade = new ClienteFacade();
        gestorApi = new GestorApi();
        objectMapper = new ObjectMapper();
        cargarClientes();
    }

    private IClienteFacade getClienteFacade() {
        if (clienteFacade == null) {
            clienteFacade = new ClienteFacade();
        }
        return clienteFacade;
    }

    private GestorApi getGestorApi() {
        if (gestorApi == null) {
            gestorApi = new GestorApi();
        }
        return gestorApi;
    }

    private ObjectMapper getObjectMapper() {
        if (objectMapper == null) {
            objectMapper = new ObjectMapper();
        }
        return objectMapper;
    }

    // Equivalente a la validación de sesión en doGet
    public void verificarSesion() {
        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        HttpSession session = (HttpSession) ec.getSession(false);

        if (session == null || session.getAttribute("usuarioLogueado") == null) {
            try {
                ec.redirect(ec.getRequestContextPath() + "/index.xhtml");
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public String obtenerVistaPorRol() {
        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        HttpSession session = (HttpSession) ec.getSession(false);

        if (session != null && session.getAttribute("usuarioLogueado") != null) {
            Usuario userLogueado = (Usuario) session.getAttribute("usuarioLogueado");
            if (userLogueado.getRol() != null) {
                switch (userLogueado.getRol()) {
                    case ADMINISTRADOR:
                        return "/view/admin_vista.xhtml?faces-redirect=true";
                    case VENDEDOR:
                        return "/view/vendedor_vista.xhtml?faces-redirect=true";
                    case CAJERO:
                        return "/view/cajero_vista.xhtml?faces-redirect=true";
                    default:
                        return "/index.xhtml?faces-redirect=true";
                }
            }
        }
        return "/index.xhtml?faces-redirect=true";
    }

    // Lógica de búsqueda y listado
    public void cargarClientes() {
        try {
            if (criterio != null && !criterio.trim().isEmpty()) {
                ClienteDTO dtoBusqueda = new ClienteDTO();
                dtoBusqueda.setNombre(criterio); // El facade busca por el nombre en el DTO
                clientes = getClienteFacade().searchCliente(dtoBusqueda);
            } else {
                clientes = getClienteFacade().getClientes();
            }

            if (clientes == null) {
                clientes = new ArrayList<>();
            }
        } catch (Exception e) {
            e.printStackTrace();
            clientes = new ArrayList<>();
        }
    }

    public void limpiarFiltro() {
        this.criterio = null;
        cargarClientes();
    }

    // consultarDocumentoApi: consulta DNI/RUC y envía el JSON al cliente
    public void consultarDocumentoApi() {
        try {
            DatosClienteApi resultado = getGestorApi().consultarDocumento(this.tipoDocumento, this.numeroDocumento);
            String json = getObjectMapper().writeValueAsString(resultado);
            this.resultadoApiJson = json;

            PrimeFaces.current().ajax().addCallbackParam("clienteJson", json);
        } catch (Exception e) {
            e.printStackTrace();
            this.resultadoApiJson = null;
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo consultar el documento."));
        }
    }

    // Sobrecarga por si se invoca pasando tipo y número directamente desde un p:remoteCommand
    public void consultarDocumentoApi(String tipo, String numero) {
        this.tipoDocumento = tipo;
        this.numeroDocumento = numero;
        consultarDocumentoApi();
    }

    // Prepara los campos limpios antes de abrir el modal de registro
    public void prepararNuevo() {
        this.id = 0;
        this.tipoCliente = null;
        this.tipoDocumento = "DNI";
        this.numeroDocumento = null;
        this.nombre = null;
        this.apellido = null;
        this.telefono = null;
        this.correo = null;
        this.direccion = null;
        this.fechaNacimiento = null;
        this.estado = "ACTIVO";
        this.resultadoApiJson = null;
    }

    // Carga los datos del cliente seleccionado antes de abrir el modal de edición
    public void prepararEdicion(ClienteDTO cliente) {
        if (cliente != null) {
            this.id = cliente.getId_cliente();
            this.tipoCliente = cliente.getTipoCliente();
            this.tipoDocumento = (cliente.getTipoDocumento() != null)
                    ? cliente.getTipoDocumento().name()
                    : "DNI";
            this.numeroDocumento = cliente.getNumeroDocumento();
            this.nombre = cliente.getNombre();
            this.apellido = cliente.getApellido();
            this.telefono = cliente.getTelefono();
            this.correo = cliente.getEmail();
            this.direccion = cliente.getDireccion();
            this.fechaNacimiento = cliente.getFechaNacimiento();
            this.estado = (cliente.getEstado() != null && cliente.getEstado() == State.inactivo)
                    ? "INACTIVO"
                    : "ACTIVO";
        }
    }

    // Acción unificada por si usas un solo modal para crear y editar
    public void guardarCliente() {
        if (this.id > 0) {
            actualizarCliente();
        } else {
            crearCliente();
        }
    }

    // Equivalente a accion = "crear"
    public void crearCliente() {
        try {
            ClienteDTO dto = construirClienteDTO();
            getClienteFacade().createCliente(dto);
            cargarClientes();
            prepararNuevo();

            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Cliente registrado correctamente."));
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo registrar el cliente."));
        }
    }

    // Equivalente a accion = "actualizar"
    public void actualizarCliente() {
        try {
            ClienteDTO dto = construirClienteDTO();
            if (this.id > 0) {
                dto.setId_cliente(this.id);
            }
            getClienteFacade().modifyCliente(dto);
            cargarClientes();

            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Cliente actualizado correctamente."));
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo actualizar el cliente."));
        }
    }

    // Equivalente a accion = "eliminar"
    public void eliminarCliente(int idCliente) {
        try {
            if (idCliente > 0) {
                getClienteFacade().deleteCliente(idCliente);
                cargarClientes();

                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Eliminado", "Cliente eliminado correctamente."));
            }
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo eliminar el cliente."));
        }
    }

    // Sobrecarga sin parámetros por si se confirma desde un modal tras seleccionar el cliente
    public void eliminarCliente() {
        eliminarCliente(this.id);
    }

    // Lógica exacta de extraerDatosDelRequest
    private ClienteDTO construirClienteDTO() {
        String numDocVal = (this.numeroDocumento != null && !this.numeroDocumento.trim().isEmpty())
                ? this.numeroDocumento.trim()
                : "";

        String telVal = (this.telefono != null && !this.telefono.trim().isEmpty())
                ? this.telefono.trim()
                : null;

        String correoVal = (this.correo != null && !this.correo.trim().isEmpty())
                ? this.correo.trim()
                : null;

        String dirVal = (this.direccion != null && !this.direccion.trim().isEmpty())
                ? this.direccion.trim()
                : null;

        String nombreVal = this.nombre != null ? this.nombre.trim() : "";
        String apellidoVal = this.apellido != null ? this.apellido.trim() : "";

        // Respaldo: si no llegó apellido separado (ej. ingreso manual) y es persona natural, se separa
        boolean esNatural = this.tipoCliente != null && this.tipoCliente.toLowerCase().contains("natural");
        if (apellidoVal.isEmpty() && esNatural && nombreVal.contains(" ")) {
            int primerEspacio = nombreVal.indexOf(" ");
            apellidoVal = nombreVal.substring(primerEspacio + 1).trim();
            nombreVal = nombreVal.substring(0, primerEspacio).trim();
        }

        TypeIdentityDocument tipoDocEnum = TypeIdentityDocument.DNI;
        if (this.tipoDocumento != null) {
            if (this.tipoDocumento.equalsIgnoreCase("RUC")) {
                tipoDocEnum = TypeIdentityDocument.RUC;
            } else if (this.tipoDocumento.equalsIgnoreCase("CE")
                    || this.tipoDocumento.equalsIgnoreCase("Carné de extranjería")) {
                tipoDocEnum = TypeIdentityDocument.CE;
            }
        }

        LocalDate fechaNac = (this.fechaNacimiento != null) ? this.fechaNacimiento : LocalDate.now();

        State estadoEnum = State.activo;
        if (this.estado != null && this.estado.equalsIgnoreCase("INACTIVO")) {
            estadoEnum = State.inactivo;
        }

        ClienteDTO dto = new ClienteDTO();
        dto.setNombre(nombreVal);
        dto.setApellido(apellidoVal);
        dto.setTipoDocumento(tipoDocEnum);
        dto.setNumeroDocumento(numDocVal);
        dto.setTelefono(telVal);
        dto.setDireccion(dirVal);
        dto.setFechaNacimiento(fechaNac);
        dto.setEmail(correoVal);
        dto.setTipoCliente(this.tipoCliente);
        dto.setEstado(estadoEnum);

        return dto;
    }

    public List<ClienteDTO> getClientes() {
        return clientes;
    }

    public void setClientes(List<ClienteDTO> clientes) {
        this.clientes = clientes;
    }

    public String getCriterio() {
        return criterio;
    }

    public void setCriterio(String criterio) {
        this.criterio = criterio;
    }

    public String getVistaActiva() {
        return vistaActiva;
    }

    public void setVistaActiva(String vistaActiva) {
        this.vistaActiva = vistaActiva;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTipoCliente() {
        return tipoCliente;
    }

    public void setTipoCliente(String tipoCliente) {
        this.tipoCliente = tipoCliente;
    }

    public String getTipoDocumento() {
        return tipoDocumento;
    }

    public void setTipoDocumento(String tipoDocumento) {
        this.tipoDocumento = tipoDocumento;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public void setNumeroDocumento(String numeroDocumento) {
        this.numeroDocumento = numeroDocumento;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public void setFechaNacimiento(LocalDate fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getResultadoApiJson() {
        return resultadoApiJson;
    }

    public void setResultadoApiJson(String resultadoApiJson) {
        this.resultadoApiJson = resultadoApiJson;
    }
}
