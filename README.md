# OnlySwapX Backend

Backend de OnlySwapX desarrollado con Spring Boot. Expone la API REST para autenticacion, usuarios, administracion, skills, ofertas, deseos, matches, intercambios, sesiones, mensajes, reviews, creditos y verificacion MFA por OTP.

## Requisitos

- Java 21
- Maven Wrapper incluido en el proyecto
- PostgreSQL
- Git

## Configuracion

1. Crear una base de datos local en PostgreSQL:

```sql
CREATE DATABASE onlyswapx;
```

2. Crear un archivo `.env` en la raiz del backend usando `.env.example` como base:

```env
DB_HOST=localhost
DB_PORT=5432
DB_NAME=onlyswapx
DB_USER=postgres
DB_PASSWORD=postgres

JWT_SECRET=CAMBIAR_EN_LOCAL
JWT_EXPIRATION=86400000
JWT_REFRESH_EXPIRATION=604800000

GEMINI_API_KEY=TU_GEMINI_API_KEY

MAIL_HOST=smtp.resend.com
MAIL_PORT=587
MAIL_USERNAME=resend
MAIL_PASSWORD=TU_RESEND_API_KEY
MAIL_FROM=onboarding@resend.dev
MAIL_SSL_ENABLE=false

AUTH_LOG_VERIFICATION_CODES=true
```

> No subir el archivo `.env` al repositorio. Solo se sube `.env.example`.

## Ejecutar en local

Desde la raiz del backend:

```bash
./mvnw spring-boot:run
```

En Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

El backend queda disponible en:

```txt
http://localhost:8080
```

## Probar

```bash
./mvnw test
```

En Windows PowerShell:

```powershell
.\mvnw.cmd test
```

## Funcionalidades principales

- Registro e inicio de sesion con JWT.
- Refresh token.
- Verificacion MFA mediante OTP por correo.
- Correo de bienvenida.
- Gestion de usuarios y roles.
- Panel administrativo mediante endpoints protegidos.
- Creacion, busqueda y administracion de skills.
- Gestion de offers y wants.
- Matches entre usuarios.
- Intercambios y sesiones.
- Mensajeria entre usuarios.
- Reviews y ratings.
- Integracion con Gemini para sugerencias o funciones de IA.

## Variables importantes

| Variable | Descripcion |
| --- | --- |
| `DB_HOST` | Host de PostgreSQL |
| `DB_PORT` | Puerto de PostgreSQL |
| `DB_NAME` | Nombre de la base de datos |
| `DB_USER` | Usuario de PostgreSQL |
| `DB_PASSWORD` | Password de PostgreSQL |
| `JWT_SECRET` | Clave secreta para firmar tokens JWT |
| `GEMINI_API_KEY` | API key de Gemini |
| `MAIL_HOST` | Host SMTP |
| `MAIL_PORT` | Puerto SMTP |
| `MAIL_USERNAME` | Usuario SMTP |
| `MAIL_PASSWORD` | Password o API key SMTP |
| `MAIL_FROM` | Correo remitente |
| `AUTH_LOG_VERIFICATION_CODES` | Muestra OTP en consola para demo local |

## Notas para demo

- Para demo local se puede dejar `AUTH_LOG_VERIFICATION_CODES=true`, asi el OTP aparece en consola si el correo tarda o falla.
- Para entrega o despliegue real debe cambiarse a `false`.
- Las credenciales reales nunca deben subirse al repositorio.

