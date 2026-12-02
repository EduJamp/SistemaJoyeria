package com.liamyimport.beanscontrollers;

import com.liamyimport.facade.EmpleadoFacade;
import com.liamyimport.facade.interfaces.IEmpleadoFacade;
import com.liamyimport.model.Usuario;
import com.liamyimport.model.dto.EmpleadoDTO;
import com.liamyimport.util.enums.TypeIdentityDocument;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Named("empleadoBean")
@ViewScoped
public class EmpleadoBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private transient IEmpleadoFacade facade;

    private List<EmpleadoDTO> empleados;
    private String criterio;
    private String vistaActiva = "empleados";

    // Campos del formulario de Empleado
    private Integer idEmpleado;
    private String nombre;
    private String apellido;
    private String tipoDocumento;
    private Integer numeroDocumento;
    private Integer telefono;
    private String direccion;
    private LocalDate fechaNacimiento;
    private Double salario;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private Integer idSede;

    @PostConstruct
    public void init() {
        facade = new EmpleadoFacade();
        cargarEmpleados();
    }

    private IEmpleadoFacade getFacade() {
        if (facade == null) {
            facade = new EmpleadoFacade();
        }
        return facade;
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

    // Lógica exacta de redirección por rol en doGet
    public String obtenerVistaPorRol() {
        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        HttpSession session = (HttpSession) ec.getSession(false);

        if (session != null && session.getAttribute("usuarioLogueado") != null) {
            Usuario userLogueado = (Usuario) session.getAttribute("usuarioLogueado");
            if (userLogueado.getRol() != null) {
                switch (userLogueado.getRol()) {
                    case ADMINISTRADOR:
                        this.vistaActiva = "empleados";
                        return "/view/admin_vista.xhtml?faces-redirect=true";
                    default:
                        return userLogueado.getRol().name().equals("VENDEDOR")
                                ? "/view/vendedor_vista.xhtml?faces-redirect=true"
                                : "/view/cajero_vista.xhtml?faces-redirect=true";
                }
            }
        }
        return "/index.xhtml?faces-redirect=true";
    }

    // Lógica exacta de búsqueda y listado en doGet
    public void cargarEmpleados() {
        try {
            if (criterio != null && !criterio.trim().isEmpty()) {
                EmpleadoDTO searchDto = new EmpleadoDTO();
                searchDto.setNombre(criterio);
                empleados = getFacade().searchEmployees(searchDto);
            } else {
                empleados = getFacade().getAllEmployees();
            }

            if (empleados == null) {
                empleados = new ArrayList<>();
            }
        } catch (Exception e) {
            e.printStackTrace();
            empleados = new ArrayList<>();
        }
    }

    public void limpiarFiltro() {
        this.criterio = null;
        cargarEmpleados();
    }

    // Prepara el formulario limpio antes de abrir el modal de registro
    public void prepararNuevo() {
        this.idEmpleado = null;
        this.nombre = null;
        this.apellido = null;
        this.tipoDocumento = null;
        this.numeroDocumento = null;
        this.telefono = null;
        this.direccion = null;
        this.fechaNacimiento = null;
        this.salario = null;
        this.fechaInicio = null;
        this.fechaFin = null;
        this.idSede = null;
    }

    // Carga los datos del empleado elegido antes de abrir el modal de edición
    public void prepararEdicion(EmpleadoDTO emp) {
        if (emp != null) {
            this.idEmpleado = emp.getIdEmpleado();
            this.nombre = emp.getNombre();
            this.apellido = emp.getApellido();
            this.tipoDocumento = (emp.getTipoDocumento() != null) ? emp.getTipoDocumento().name() : null;
            this.numeroDocumento = emp.getNumeroDocumento();
            this.telefono = emp.getTelefono();
            this.direccion = emp.getDireccion();
            this.fechaNacimiento = emp.getFechaNacimiento();
            this.salario = emp.getSalario();
            this.fechaInicio = emp.getFechaInicio();
            this.fechaFin = emp.getFechaFin();
            this.idSede = emp.getIdSede();
        }
    }

    // Acción unificada por si usas un solo modal para crear y editar
    public void guardarEmpleado() {
        if (this.idEmpleado != null && this.idEmpleado > 0) {
            actualizarEmpleado();
        } else {
            crearEmpleado();
        }
    }

    // Equivalente a accion = "crear"
    public void crearEmpleado() {
        try {
            EmpleadoDTO dto = construirEmpleadoDTO();
            if (dto != null) {
                getFacade().addEmployee(dto);
                cargarEmpleados();
                prepararNuevo();
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Empleado registrado correctamente."));
            }
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo registrar el empleado."));
        }
    }

    // Equivalente a accion = "actualizar"
    public void actualizarEmpleado() {
        try {
            EmpleadoDTO dto = construirEmpleadoDTO();
            if (dto != null) {
                if (this.idEmpleado != null && this.idEmpleado > 0) {
                    dto.setIdEmpleado(this.idEmpleado);
                }
                getFacade().updateEmployees(dto);
                cargarEmpleados();
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Éxito", "Empleado actualizado correctamente."));
            } else {
                System.out.println("Error: No se pudo extraer el DTO del formulario de actualización.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo actualizar el empleado."));
        }
    }

    // Equivalente a accion = "eliminar"
    public void eliminarEmpleado(int id) {
        try {
            if (id > 0) {
                getFacade().deleteEmployees(id);
                cargarEmpleados();
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Eliminado", "Empleado eliminado correctamente."));
            }
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo eliminar el empleado."));
        }
    }

    // Sobrecarga sin parámetros por si se confirma desde un modal tras seleccionar el empleado
    public void eliminarEmpleado() {
        if (this.idEmpleado != null) {
            eliminarEmpleado(this.idEmpleado);
        }
    }

    // Lógica exacta de extraerEmpleadoDelFormulario
    private EmpleadoDTO construirEmpleadoDTO() {
        try {
            EmpleadoDTO dto = new EmpleadoDTO();

            dto.setNombre(this.nombre);
            dto.setApellido(this.apellido);

            if (this.tipoDocumento != null && !this.tipoDocumento.isEmpty()) {
                dto.setTipoDocumento(TypeIdentityDocument.valueOf(this.tipoDocumento));
            }

            if (this.numeroDocumento != null) {
                dto.setNumeroDocumento(this.numeroDocumento);
            }

            if (this.telefono != null) {
                dto.setTelefono(this.telefono);
            }

            dto.setDireccion(this.direccion);

            if (this.fechaNacimiento != null) {
                dto.setFechaNacimiento(this.fechaNacimiento);
            }

            if (this.salario != null) {
                dto.setSalario(this.salario);
            }

            if (this.fechaInicio != null) {
                dto.setFechaInicio(this.fechaInicio);
            }

            if (this.fechaFin != null) {
                dto.setFechaFin(this.fechaFin);
            }

            if (this.idSede != null) {
                dto.setIdSede(this.idSede);
            }

            return dto;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // Helper para poblar <p:selectOneMenu> con los valores del enum TypeIdentityDocument
    public TypeIdentityDocument[] getTiposDocumento() {
        return TypeIdentityDocument.values();
    }

    // Getters y Setters
    public List<EmpleadoDTO> getEmpleados() {
        return empleados;
    }

    public void setEmpleados(List<EmpleadoDTO> empleados) {
        this.empleados = empleados;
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

    public Integer getIdEmpleado() {
        return idEmpleado;
    }

    public void setIdEmpleado(Integer idEmpleado) {
        this.idEmpleado = idEmpleado;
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

    public String getTipoDocumento() {
        return tipoDocumento;
    }

    public void setTipoDocumento(String tipoDocumento) {
        this.tipoDocumento = tipoDocumento;
    }

    public Integer getNumeroDocumento() {
        return numeroDocumento;
    }

    public void setNumeroDocumento(Integer numeroDocumento) {
        this.numeroDocumento = numeroDocumento;
    }

    public Integer getTelefono() {
        return telefono;
    }

    public void setTelefono(Integer telefono) {
        this.telefono = telefono;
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

    public Double getSalario() {
        return salario;
    }

    public void setSalario(Double salario) {
        this.salario = salario;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDate fechaFin) {
        this.fechaFin = fechaFin;
    }

    public Integer getIdSede() {
        return idSede;
    }

    public void setIdSede(Integer idSede) {
        this.idSede = idSede;
    }
}
