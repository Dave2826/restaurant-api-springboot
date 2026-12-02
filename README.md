# Restaurant API

## Proyecto de gestión de restaurante

API REST desarrollada como parte del proyecto académico de Programación Aplicada. Su propósito es proporcionar una base para la gestión de las operaciones de un restaurante, facilitando el manejo de platillos, mesas, pedidos y usuarios, así como la comunicación con una aplicación móvil.

El proyecto ha evolucionado incorporando mejoras en seguridad, autenticación, validación de datos y control de las operaciones del sistema.

---

## Objetivo del proyecto

Desarrollar un sistema que permita gestionar las principales operaciones de un restaurante mediante servicios que puedan ser utilizados desde una aplicación cliente, manteniendo la integridad de la información y controlando el acceso a las funciones del sistema.

---

## Funcionalidades desarrolladas

### Gestión del restaurante
- Administración de mesas.
- Registro, consulta y gestión de platillos.
- Organización de pedidos.
- Administración de los detalles y cantidades de cada pedido.
- Consulta de pedidos según su estado.

### Gestión de pedidos
- Creación de pedidos con sus productos y detalles asociados.
- Registro de cantidades y precios.
- Cálculo de importes de los productos.
- Validación de precios desde el servidor para evitar depender de los valores enviados por el cliente.
- Conservación de la relación entre pedidos y sus detalles.

### Acceso y seguridad
- Inicio de sesión tradicional.
- Integración con Firebase Authentication.
- Validación de identidad y correo institucional.
- Allowlist de dominios autorizados: `@tecdesoftware.edu.mx` y `@gmail.com`.
- Variable `FIREBASE_ALLOWED_DOMAIN` y su valor por defecto: `tecdesoftware.edu.mx, gmail.com`.
  No está definida en el entorno de desarrollo; el valor aplica desde `application.yml`.
- Generación de credenciales de acceso para el sistema.
- Protección de los recursos que requieren autenticación.
- Control de acceso mediante roles.
- Manejo controlado de errores de autenticación y acceso.

---

## Mejoras implementadas

Durante el desarrollo se incorporaron mejoras para fortalecer el funcionamiento del sistema:

- Integración de autenticación mediante Firebase.
- Vinculación y gestión de usuarios autenticados.
- Protección de las operaciones del sistema.
- Validación de la información recibida.
- Control de precios desde el servidor.
- Mejor manejo de errores y respuestas del sistema.
- Mejor organización de la información y de las responsabilidades de la aplicación.
- Validaciones automatizadas para distintos escenarios de funcionamiento.

---

## Evidencias de funcionamiento

Se cuenta con las siguientes evidencias de desarrollo y validación:

| Validación | Resultado |
|---|---|
| Inicio de sesión tradicional | Implementado |
| Integración de Firebase Authentication | Implementada y validada en el cliente |
| Allowlist de dominios Firebase | `tecdesoftware.edu.mx, gmail.com` implementada y verificada E2E |
| Protección de recursos | Implementada |
| Gestión de platillos | Implementada |
| Gestión de pedidos y detalles | Implementada |
| Validación de precios desde el servidor | Implementada |
| Manejo de errores de autenticación | Implementado |
| Pruebas automatizadas del backend | Desarrolladas |

Las validaciones permiten comprobar tanto el funcionamiento de las operaciones principales como el comportamiento del sistema ante solicitudes no autorizadas o datos incorrectos.

---

## Aprovisionamiento inicial

Al iniciar la aplicación se siembra únicamente el catálogo base (15 platillos) y las 10 mesas cuando esas tablas están vacías. No se insertan datos de demostración ni pedidos de ejemplo.

El usuario administrador **no tiene contraseña por defecto**. Para aprovisionarlo:

1. Defina la variable de entorno `APP_ADMIN_PASSWORD` con una contraseña segura antes del primer arranque. El inicializador crea el usuario `admin` con la contraseña codificada (BCrypt) y rol `ADMIN`.
2. Si la aplicación arrancó sin la variable, defínala y reinicie: el inicializador comprueba la existencia de `admin` por nombre y lo crea aunque ya existan otros usuarios.
3. Si `APP_ADMIN_PASSWORD` no está definida o está vacía, el administrador no se crea y se registra una advertencia en el log.

Para rotar la contraseña del administrador existente, actualice su hash BCrypt por un canal operativo autorizado; la aplicación nunca almacena ni registra contraseñas en claro.

---

## Tecnologías utilizadas

- Java
- Spring Boot
- PostgreSQL
- Firebase Authentication
- Spring Security
- JWT
- Gradle
- Flutter (aplicación cliente)

---

## Estado del proyecto

El backend cuenta con las funcionalidades principales de gestión del restaurante y con mejoras implementadas en autenticación, seguridad y validación de operaciones.

El proyecto continúa en desarrollo, con el objetivo de consolidar su integración con la aplicación cliente, mejorar la estabilidad de sus funcionalidades y mantener la seguridad e integridad de los datos.

---

## Proyecto académico

Proyecto desarrollado en el contexto de Ingeniería de Software y Programación Aplicada.

**Autor:** David Morales Guerrero