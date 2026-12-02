# Sistema de Gestión de Ventas e Inventario - Liamy Import

Aplicación web desarrollada para optimizar la gestión de inventario, control de caja, promociones y punto de venta en una empresa de bijouterie multi-sede.

---

## Características Principales

* **Gestión de Ventas y Punto de Venta (POS):** Registro de ventas con tarifas dinámicas por volumen (unidad, 1/4 de docena, 1/2 docena y docena), cálculo de ahorro por mayoreo, emisión de boleta/factura y múltiples métodos de pago (Efectivo, Tarjeta, Yape, Plin, Transferencia, SIP).
* **Control de Inventario y Sedes:** Administración de catálogo de productos, categorías, precios por paquete y seguimiento de stock por sede.
* **Control de Caja:** Apertura y cierre de caja con conciliación de montos físicos y del sistema.
* **Promociones y Clientes:** Gestión de campañas de descuento por sede y cartera de clientes con búsqueda rápida por nombre o documento.
* **Roles y Seguridad:** Control de acceso por perfiles (**Administrador**, **Vendedor** y **Cajero**), soporte para tema claro/oscuro e internacionalización (**ES / EN**).

---

## Tecnologías Utilizadas

**Frontend:**

![cliente](https://skillicons.dev/icons?i=html,css,js,bootstrap)

* JSF (Jakarta / JavaServer Faces) & PrimeFaces
* HTML5, CSS3, Bootstrap 5 y JavaScript

**Backend:**

![servidor](https://skillicons.dev/icons?i=java)

* Java (Servlets / Managed Beans)
* Apache Tomcat / Payara / GlassFish (Servidor de aplicaciones Java EE / Jakarta EE)

**Base de Datos:**

![bd](https://skillicons.dev/icons?i=postgres)

* PostgreSQL

---

## Diagrama de Base de Datos

![Diagrama de Base de Datos](/imagenes/LiamyImportJSP.drawio.png)

---

## Requisitos Previos

Antes de ejecutar el proyecto en tu entorno local, asegúrate de contar con:

1. **JDK 17** (o la versión de Java configurada en tu `pom.xml` / proyecto).
2. **Apache Maven** (si el proyecto es Maven) o **Apache Tomcat 9 / 10**.
3. **PostgreSQL 14+** instalado y en ejecución.
4. Un IDE compatible con proyectos Java Web (**NetBeans**, **IntelliJ IDEA** o **Eclipse**).

---

## Cómo Ejecutar el Proyecto

### 1. Clonar el repositorio

```bash
git clone [https://github.com/EduJamp/NOMBRE_DE_TU_REPOSITORIO.git](https://github.com/EduJamp/NOMBRE_DE_TU_REPOSITORIO.git)
cd NOMBRE_DE_TU_REPOSITORIO
```

### 2. Configurar la Base de Datos en PostgreSQL

1. Abre **pgAdmin** o la terminal `psql` y crea la base de datos:

```sql
CREATE DATABASE liamy_import_db;
```

2. Ejecuta el script DDL incluido en el repositorio (`database/schema.sql`) para crear todas las tablas y relaciones:

```bash
psql -U postgres -d liamy_import_db -f database/schema.sql
```

3. *(Opcional)* Inserta registros iniciales para `Sede`, `MetodoPago`, `Empleado` y al menos un `Usuario` con rol `ADMINISTRADOR` para poder iniciar sesión.

### 3. Configurar la Conexión a PostgreSQL

Ubica el archivo de conexión a base de datos en el proyecto (por ejemplo, `src/main/java/.../Conexion.java` o `src/main/resources/application.properties` / `persistence.xml`) y actualiza tus credenciales locales:

```java
String url = "jdbc:postgresql://localhost:5432/liamy_import_db";
String user = "postgres";
String password = "TU_PASSWORD_POSTGRES";
```

### 4. Compilar y Desplegar

#### Opción A: Desde NetBeans / IDE
1. Abre el proyecto en **NetBeans** (o tu IDE de preferencia).
2. Verifica que esté asociado a tu servidor **Apache Tomcat** (o GlassFish/Payara).
3. Haz clic derecho sobre el proyecto y selecciona **Clean and Build**.
4. Haz clic en **Run** para iniciar el servidor y abrir la aplicación.

#### Opción B: Desde la Terminal (Maven)
```bash
mvn clean package
```
Luego copia el archivo `.war` generado en `target/` dentro de la carpeta `webapps/` de tu **Apache Tomcat** e inicia el servidor (`startup.bat` en Windows o `./startup.sh` en Linux/Mac).

### 5. Acceder al Sistema

Abre tu navegador web e ingresa a:

```text
http://localhost:8081/NOMBRE_DEL_CONTEXTO/
```

---

## Estructura General del Proyecto

```text
├── database/              # Scripts SQL (DDL de creación de tablas)
├── imagenes/              # Diagrama entidad-relación (Draw.io)
├── src/
│   └── main/
│       ├── java/          # Beans, Servlets, Modelos, DAOs y Utilidades
│       ├── resources/     # Archivos de idiomas (messages_es / messages_en)
│       └── webapp/        # Vistas XHTML / JSP, CSS, JS e imágenes
└── pom.xml                # Dependencias y configuración de compilación
```

---

## Autor

- [@EduJamp](https://www.github.com/EduJamp)
