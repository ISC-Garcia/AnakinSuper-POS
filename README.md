# AnakinSuper

Punto de venta web para un supermercado. El proyecto nació como versión web de AnakinDrugStore y se amplió a ventas, caja, compras, inventario, clientes y reportes.

| Carpeta | Contenido |
| --- | --- |
| `Super/` | API de Spring Boot y Java 17 |
| `pos-frontend/` | Interfaz de React y Vite |
| `database/` | Esquema MySQL y procedimientos del proyecto |
| `Rfid_Esp32AnakinDruStore*/` | Variantes del lector RFID para ESP32 |

## Arranque local con Docker

Instala Docker con Compose. Desde la raíz del proyecto, prepara el archivo de configuración.

```powershell
if (!(Test-Path .env)) { Copy-Item .env.example .env }
notepad .env
```

Elige valores propios para `DB_PASSWORD`, `DB_ROOT_PASSWORD` y `SEED_PASSWORD`. La contraseña de prueba debe tener al menos 12 caracteres y ocupar como máximo 72 bytes UTF-8. Guarda y ejecuta estos comandos.

```powershell
docker compose up -d --build --wait
docker compose logs backend
```

Abre [http://localhost:5174](http://localhost:5174). El backend y MySQL se comunican dentro de Docker. Si el puerto web está ocupado, cambia `WEB_PORT` en el archivo local.

Hibernate crea las tablas de la aplicación. Con `SEED_ENABLED=true`, el primer inicio carga una sucursal, empleados, productos y operaciones ficticias. Si ya hay datos, se omite la carga. El volumen de MySQL conserva los datos al detener Compose. `database/schema.sql` conserva la estructura y los procedimientos para una instalación manual.

| Rol | Número de empleado |
| --- | --- |
| Gerente | `1` |
| Encargado con permisos especiales | `200101` |
| Encargado | `200102` |
| Cajero | `300101` |

Los cuatro accesos usan el valor inicial de `SEED_PASSWORD`. Cambiarlo después de inicializar la base no cambia las contraseñas guardadas.

## Correo, impresión y RFID

- Para usar Gmail por SMTP, configura `MAIL_HOST=smtp.gmail.com`, `MAIL_PORT=587`, `MAIL_USER` con tu dirección y `MAIL_PASSWORD` con tu contraseña de aplicación. La imagen opcional del correo de bienvenida se configura con `MAIL_WELCOME_IMAGE_URL`. Los correos del seed son ficticios. Usa un destinatario propio para probar el envío.
- Instala el controlador de la impresora y QZ Tray en la computadora que usa la caja. Selecciona en la aplicación el nombre que la impresora tiene en el sistema. También puedes imprimir el PDF desde el navegador.
- Carga el sketch Web en el ESP32 con las bibliotecas MFRC522 y BleKeyboard. Empareja el lector como teclado Bluetooth y enfoca el campo RFID dentro del formulario. El lector escribe el UID y confirma con Enter.

Las plantillas `.env.example` se pueden publicar. Los archivos `.env` son de cada instalación. Este Compose está pensado para uso local en la computadora que ejecuta Docker.
