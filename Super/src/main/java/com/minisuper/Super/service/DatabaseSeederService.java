package com.minisuper.Super.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.DayOfWeek;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DatabaseSeederService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${app.seed.enabled:false}")
    private boolean seedEnabled;
    @Value("${app.seed.password:}")
    private String seedPassword;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final Random random = new Random(2026);

    private String encriptarRFID(String rfidPlano) {
        if (rfidPlano == null || rfidPlano.isEmpty()) return null;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rfidPlano.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            return rfidPlano;
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> ejecutarPobladoMasivo() {
        Map<String, Object> resumen = new HashMap<>();

        if (!seedEnabled) throw new IllegalStateException("Carga demo deshabilitada.");
        if (seedPassword == null || seedPassword.length() < 12
                || seedPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("SEED_PASSWORD debe tener al menos 12 caracteres y como máximo 72 bytes UTF-8.");
        }
        // No se borran ni se mezclan registros existentes. Tablas creadas por Hibernate.
        String[] tablas = {"BitacoraAuditoria", "DetalleVenta", "ticket", "DetalleCompra",
            "Obtiene", "Compra", "Realiza", "OperacionCaja", "Lote", "Producto",
            "Proveedor", "Cliente", "Empleado", "RedesPermitidas", "configuracionsucursal"};
        for (String tabla : tablas) {
            Long cantidad = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + tabla, Long.class);
            if (cantidad != null && cantidad > 0) {
                return Map.of("estado", "Base con datos. Se omitió la carga inicial.");
            }
        }
        random.setSeed(2026);
        // 50 días completos hasta ayer, en la zona horaria del proyecto.
        LocalDate fechaFin = LocalDate.now(ZoneId.of("America/Mexico_City")).minusDays(1);
        LocalDate fechaInicio = fechaFin.minusDays(49);

        // 3. Configuración de Sucursal y Redes Permitidas
        jdbcTemplate.update(
            "INSERT INTO configuracionsucursal (IdSucursal, NombreComercial, RazonSocial, Rfc, Direccion, Telefono, CorreoContacto, LemaTicket, PieTicket, LogotipoUrl, ImpresoraPredeterminada) " +
            "VALUES (1, 'Anakin''s Super', 'Anakin Super de Demostración', 'ASU260919XYZ', 'Dirección de demostración', '0000000000', 'soyanakin@anakinsuper.example', 'Los guardianes de tu dinero', 'GRACIAS POR SU COMPRA, VUELVA PRONTO', '/logo.png', 'POS-58')"
        );
        jdbcTemplate.update("INSERT INTO RedesPermitidas (IdRed, NombreIdentificador, DireccionIp, Activo) VALUES (1, 'Terminal Localhost IPv4', '127.0.0.1', 1)");
        jdbcTemplate.update("INSERT INTO RedesPermitidas (IdRed, NombreIdentificador, DireccionIp, Activo) VALUES (2, 'Terminal Localhost IPv6', '::1', 1)");
        jdbcTemplate.update("INSERT INTO RedesPermitidas (IdRed, NombreIdentificador, DireccionIp, Activo) VALUES (3, 'Red LAN Cajas Mostrador', '192.168.1.0/24', 1)");

        // 4. Empleados (1 Gerente ID 1 + 13 colaboradores) - Contraseña: SEED_PASSWORD
        String passHash = passwordEncoder.encode(seedPassword);

        jdbcTemplate.update(
            "INSERT INTO Empleado (IdEmpleado, Nombre, ApellidoPaterno, ApellidoMaterno, Permisos, Tipo, Correo, Contrasena, UIDTarjeta, Activo, Eliminado) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            1, "Gerente", "De", "Prueba", "S", "Gerente", "gerente@anakinsuper.example", passHash, encriptarRFID("GERENTE01"), "1", 0
        );
        jdbcTemplate.update(
            "INSERT INTO Empleado (IdEmpleado, Nombre, ApellidoPaterno, ApellidoMaterno, Permisos, Tipo, Correo, Contrasena, UIDTarjeta, Activo, Eliminado) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            200101, "Carlos", "Mendoza", "Silva", "S", "Encargado", "carlos.mendoza@anakinsuper.example", passHash, encriptarRFID("ENCARGADO01"), "1", 0
        );
        jdbcTemplate.update(
            "INSERT INTO Empleado (IdEmpleado, Nombre, ApellidoPaterno, ApellidoMaterno, Permisos, Tipo, Correo, Contrasena, UIDTarjeta, Activo, Eliminado) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            200102, "Valeria", "Herrera", "Gomez", "N", "Encargado", "valeria.herrera@anakinsuper.example", passHash, encriptarRFID("ENCARGADO02"), "1", 0
        );
        jdbcTemplate.update(
            "INSERT INTO Empleado (IdEmpleado, Nombre, ApellidoPaterno, ApellidoMaterno, Permisos, Tipo, Correo, Contrasena, UIDTarjeta, Activo, Eliminado) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            200103, "Roberto", "Castro", "Ortiz", "N", "Encargado", "roberto.castro@anakinsuper.example", passHash, encriptarRFID("ENCARGADO03"), "1", 0
        );

        String[][] cajeros = {
            {"300101", "Ana Paula", "Dominguez", "Vega", "ana.dominguez@anakinsuper.example", "CAJERO101"},
            {"300102", "Luis Fernando", "Morales", "Cruz", "luis.morales@anakinsuper.example", "CAJERO102"},
            {"300103", "Diana Laura", "Paredes", "Ruiz", "diana.paredes@anakinsuper.example", "CAJERO103"},
            {"300104", "Jorge Alberto", "Gutierrez", "Luna", "jorge.gutierrez@anakinsuper.example", "CAJERO104"},
            {"300105", "Maria Fernanda", "Soto", "Lara", "maria.soto@anakinsuper.example", "CAJERO105"},
            {"300106", "Miguel Angel", "Navarro", "Rios", "miguel.navarro@anakinsuper.example", "CAJERO106"},
            {"300107", "Sofia Elena", "Vargas", "Reyes", "sofia.vargas@anakinsuper.example", "CAJERO107"},
            {"300108", "Ricardo Javier", "Medina", "Flores", "ricardo.medina@anakinsuper.example", "CAJERO108"},
            {"300109", "Gabriela Beatriz", "Aguilar", "Ponce", "gabriela.aguilar@anakinsuper.example", "CAJERO109"},
            {"300110", "Daniel Alejandro", "Rivas", "Romero", "daniel.rivas@anakinsuper.example", "CAJERO110"}
        };
        for (String[] c : cajeros) {
            jdbcTemplate.update(
                "INSERT INTO Empleado (IdEmpleado, Nombre, ApellidoPaterno, ApellidoMaterno, Permisos, Tipo, Correo, Contrasena, UIDTarjeta, Activo, Eliminado) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                Integer.parseInt(c[0]), c[1], c[2], c[3], "N", "Empleado", c[4], passHash, encriptarRFID(c[5]), "1", 0
            );
        }

        // 5. Padrón de 350 Clientes Únicos
        jdbcTemplate.update(
            "INSERT INTO Cliente (IdCliente, Nombre, ApellidoPaterno, ApellidoMaterno, NumeroTelefono, Correo, UIDTarjeta, Puntos, Eliminado) " +
            "VALUES ('1', 'Publico', 'En', 'General', '0000000001', 'publiqueengeneral@gmail.example', NULL, 0.00, 0)"
        );

        String[] nombresPila = {
            "Santiago", "Mateo", "Sebastian", "Leonardo", "Emiliano", "Diego", "Daniel", "Alexander", "Joaquin", "Nicolas",
            "Alejandro", "Samuel", "Eduardo", "Benjamin", "Lucas", "Gabriel", "Rodrigo", "Mauricio", "Ignacio", "Fernando",
            "Valentina", "Camila", "Sofia", "Mariana", "Luciana", "Valeria", "Isabella", "Daniela", "Gabriela", "Victoria",
            "Jimena", "Renata", "Andrea", "Natalia", "Fernanda", "Elena", "Fatima", "Adriana", "Paulina", "Romina"
        };
        String[] apellidosP = {
            "Hernandez", "Garcia", "Martinez", "Lopez", "Gonzalez", "Perez", "Rodriguez", "Sanchez", "Ramirez", "Cruz",
            "Gomez", "Flores", "Morales", "Vazquez", "Jimenez", "Reyes", "Diaz", "Torres", "Gutierrez", "Ruiz",
            "Mendoza", "Aguilar", "Ortiz", "Moreno", "Castillo", "Alvarez", "Romero", "Ramos", "Ibarra", "Medina"
        };
        String[] apellidosM = {
            "Salazar", "Guzman", "Delgado", "Castro", "Vargas", "Rios", "Pena", "Contreras", "Guerrero", "Cano",
            "Estrada", "Bautista", "Cortes", "Lara", "Maldonado", "Carrillo", "Cervantes", "Navarro", "Soto", "Pacheco"
        };

        List<String> idClientes = new ArrayList<>();
        Map<String, BigDecimal> puntosClientes = new HashMap<>();
        Map<String, LocalDate> ultimaCompraCliente = new HashMap<>();

        for (int i = 0; i < 350; i++) {
            String idCli = UUID.randomUUID().toString();
            idClientes.add(idCli);
            String nom = nombresPila[i % nombresPila.length];
            String ap1 = apellidosP[(i + (i / nombresPila.length)) % apellidosP.length];
            String ap2 = apellidosM[(i * 3 + 5) % apellidosM.length];
            String tel = "229" + String.format("%07d", 3000000 + i);
            String mail = nom.toLowerCase() + "." + ap1.toLowerCase() + (i + 1) + "@cliente.example";

            puntosClientes.put(idCli, BigDecimal.valueOf(random.nextInt(60) + 15.00));
            jdbcTemplate.update(
                "INSERT INTO Cliente (IdCliente, Nombre, ApellidoPaterno, ApellidoMaterno, NumeroTelefono, Correo, UIDTarjeta, Puntos, Eliminado) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0)",
                idCli, nom, ap1, ap2, tel, mail, encriptarRFID("CLI" + String.format("%04d", i + 1)), puntosClientes.get(idCli)
            );
        }

        // 6. 45 Proveedores Oficiales por Giro
        String[][] provData = {
            {"Nadro Farmacéutica", "Distribución", "Nacional", "2299210001", "abasto@nadro.example"},          // 0
            {"Marzam Farmacéutica", "Logística", "Sureste", "2299210002", "contacto@marzam.example"},          // 1
            {"Laboratorios Pisa", "Especialidades", "Médicas", "2299210003", "hospital@pisa.example"},        // 2
            {"Bayer de México", "Salud y Cuidado", "Nacional", "2299210004", "atencion@bayer.example"},        // 3
            {"Pfizer México", "Biológicos", "Industrial", "2299210005", "comercial@pfizer.example"},           // 4
            {"Grupo Bimbo", "Panificación", "Sureste", "2299210006", "pedidos@bimbo.example"},                 // 5
            {"Coca-Cola FEMSA", "Bebidas", "Golfo", "2299210007", "ventas@femsa.example"},                     // 6
            {"Sabritas Pepsico", "Alimentos", "Botanas", "2299210008", "rutas@pepsico.example"},               // 7
            {"Barcel de México", "Botanas", "Sureste", "2299210009", "ventas@barcel.example"},                 // 8
            {"Jumex Jugos", "Bebidas y Frutas", "Concentrados", "2299210010", "nectar@jumex.example"},         // 9
            {"Peñafiel Manantiales", "Aguas Minerales", "Refrescos", "2299210011", "mineral@penafiel.example"}, // 10
            {"Grupo Modelo", "Cervezas", "Corona", "2299210012", "logistica@gmodelo.example"},                 // 11
            {"Heineken México", "Cervecería", "Cuauhtémoc", "2299210013", "deposito@heineken.example"},          // 12
            {"Verde Valle Granos", "Arroz y Frijol", "Selección", "2299210014", "granos@verdevalle.example"},  // 13
            {"Nutrioli Aceites", "Aceites Puros", "Soya", "2299210015", "salud@nutrioli.example"},             // 14
            {"La Fina Sales", "Sal y Condimentos", "Marinos", "2299210016", "contacto@lafina.example"},        // 15
            {"Herdez Alimentos", "Salsas y Envasados", "Nacionales", "2299210017", "ventas@herdez.example"},   // 16
            {"La Costeña", "Conservas", "Enlatados", "2299210018", "comercial@lacostena.example"},             // 17
            {"McCormick México", "Mayonesas y Especias", "Herdez", "2299210019", "especias@mccormick.example"},// 18
            {"Gruma Maseca", "Harinas", "Nixtamal", "2299210020", "harinas@gruma.example"},                       // 19
            {"Nestlé México", "Alimentos Infantil", "Abarrotes", "2299210021", "mayoreo@nestle.example"},       // 20
            {"Gamesa Galletas", "Galletas Dulces", "Pepsico", "2299210022", "galletas@gamesa.example"},        // 21
            {"Grupo Lala", "Derivados", "Lácteos", "2299210023", "distribuidor@lala.example"},                 // 22
            {"Alpura Alimentos", "Pasteurizados", "Golfo", "2299210024", "refrigerados@alpura.example"},       // 23
            {"Danone de México", "Yoghurts", "Digestivos", "2299210025", "frescos@danone.example"},               // 24
            {"Sigma Alimentos Fud", "Lácteos y Carnes", "Comercial", "2299210026", "frio@sigma.example"},       // 25
            {"San Rafael Delicatessen", "Embutidos", "Finos", "2299210027", "gourmet@sanrafael.example"},      // 26
            {"Avícola Los Mangos", "Huevo Fresco", "Veracruz", "2299210028", "huevo@mangos.example"},          // 27
            {"Procter & Gamble", "Detergentes", "Nacional", "2299210029", "cuentas@pg.example"},                   // 28
            {"Unilever México", "Cuidado Personal", "Industrial", "2299210030", "pedidos@unilever.example"},      // 29
            {"Kimberly-Clark", "Higiene y Papel", "México", "2299210031", "institucional@kcc.example"},          // 30
            {"Jabonería La Corona", "Jabones y Aceites", "Zote", "2299210032", "corona@lacorona.example"},     // 31
            {"Colgate-Palmolive", "Higiene Bucal", "México", "2299210033", "ventas@colpal.example"},              // 32
            {"Central de Abastos Jarocha", "Frutas y Verduras", "Frescas", "2299210034", "abasto@frutasjarochas.example"}, // 33
            {"SuKarne Alimentos", "Cárnicos", "Empacados", "2299210035", "carnes@sukarne.example"},               // 34
            {"Bachoco Avícola", "Pollo y Huevo", "Sureste", "2299210036", "avicola@bachoco.example"},         // 35
            {"Pescadería El Puerto", "Mariscos Congelados", "Golfo", "2299210037", "pescados@puerto.example"},  // 36
            {"Purina PetCare", "Nutrición Canina", "Mascotas", "2299210038", "pedigree@purina.example"},       // 37
            {"Mars Pet Nutrition", "Alimento Felino", "Whiskas", "2299210039", "croquetas@mars.example"},        // 38
            {"Truper Herramientas", "Ferretería Básica", "Ferretera", "2299210040", "ferre@truper.example"},   // 39
            {"Philips Iluminación", "Lámparas LED", "Eléctrica", "2299210041", "focos@philips.example"},          // 40
            {"Duracell Baterías", "Pilas Alcalinas", "Energía", "2299210042", "pilas@duracell.example"},          // 41
            {"Productos Scribe", "Papelería Escolar", "Cuadernos", "2299210043", "escolar@scribe.example"},    // 42
            {"Cervecería Allende", "Cerveza Artesanal", "Gourmet", "2299210044", "artesanal@allende.example"}, // 43
            {"Comercializadora Altea", "Abarrotes Varios", "Mayoreo", "2299210045", "abastos@altea.example"}   // 44
        };

        List<String> idProveedores = new ArrayList<>();
        for (String[] pv : provData) {
            String idP = UUID.randomUUID().toString();
            idProveedores.add(idP);
            jdbcTemplate.update(
                "INSERT INTO Proveedor (IdProveedor, Nombre, ApellidoPaterno, ApellidoMaterno, NumeroTelefono, Correo, Eliminado) VALUES (?, ?, ?, ?, ?, ?, 0)",
                idP, pv[0], pv[1], pv[2], pv[3], pv[4]
            );
        }

        // 7. Catálogo de 210 Productos Asignados a su Proveedor Legítimo
        List<ProductoSeed> catalogo = generarProductosCatalogo();
        for (int i = 0; i < catalogo.size(); i++) {
            ProductoSeed p = catalogo.get(i);
            p.idProducto = i + 1;
            jdbcTemplate.update(
                "INSERT INTO Producto (IdProducto, nombre, concentracionProducto, tipoPresentacion, tipoEnvase, unidadesPorEnvase, categoria, descripcion, codigoBarras, Receta, precioEmpleado, precioInvitado, Eliminado, CostoUltimaCompra, MargenGanancia, TasaIva, SubcategoriaMedica) " +
                "VALUES (?, ?, ?, ?, ?, 1.0, ?, ?, ?, ?, ?, ?, 0, ?, ?, ?, ?)",
                p.idProducto, p.nombre, p.concentracion, p.presentacion, p.envase, p.categoria, p.descripcion, p.codigoBarras,
                String.valueOf(p.receta), p.precioEmpleado, p.precioInvitado, p.costo, p.margen, p.tasaIva, p.subCat
            );
        }

        Map<Integer, List<ProductoSeed>> prodsPorProveedor = catalogo.stream()
            .collect(Collectors.groupingBy(p -> p.provIndex));

        // Segmentación de productos para simular arquetipos de compra realistas
        List<ProductoSeed> prodsAntojo = catalogo.stream()
            .filter(p -> p.categoria.equals("Bebidas y Botanas") || p.categoria.equals("Panadería") || (p.categoria.equals("Farmacia") && p.receta == 'N'))
            .collect(Collectors.toList());

        List<ProductoSeed> prodsConvivio = catalogo.stream()
            .filter(p -> p.nombre.contains("Cerveza") || p.categoria.equals("Bebidas y Botanas") || p.nombre.contains("Botana") || p.nombre.contains("Papas"))
            .collect(Collectors.toList());

        List<ProductoSeed> prodsFarmacia = catalogo.stream()
            .filter(p -> p.categoria.equals("Farmacia"))
            .collect(Collectors.toList());

        List<ProductoSeed> prodsMandado = catalogo.stream()
            .filter(p -> p.categoria.equals("Abarrotes") || p.categoria.equals("Lácteos y Salchichonería") || p.categoria.equals("Panadería") || p.categoria.equals("Limpieza y Hogar") || p.categoria.equals("Frutas y Verduras") || p.categoria.equals("Carnes y Pescados"))
            .collect(Collectors.toList());

        // 8. ABASTECIMIENTO INICIAL Y RESURTIDO (Garantiza stock para todos los 210 artículos)
        int compraSeq = 1;
        int loteSeq = 1;
        int detalleCompraSeq = 1;
        int auditoriaSeq = 1;

        // Auditorías de configuración inicial
        jdbcTemplate.update(
            "INSERT INTO BitacoraAuditoria (IdAuditoria, Accion, Detalles, DireccionIp, FechaHora, IdEmpleado, Modulo, NombreEmpleado, Rol) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            auditoriaSeq++, "INICIO_SISTEMA", "Arranque maestro del sistema de punto de venta e inventario.", "127.0.0.1", fechaInicio.atTime(6, 0), 1, "SISTEMA", "Joaquin Garcia Ramos", "Gerente"
        );

        String[] empAudits = {
            "Carlos Mendoza", "Valeria Herrera", "Roberto Castro", "Ana Paula Dominguez", "Luis Fernando Morales",
            "Diana Laura Paredes", "Jorge Alberto Gutierrez", "Maria Fernanda Soto", "Miguel Angel Navarro",
            "Sofia Elena Vargas", "Ricardo Javier Medina", "Gabriela Beatriz Aguilar", "Daniel Alejandro Rivas"
        };
        int[] empIds = {200101, 200102, 200103, 300101, 300102, 300103, 300104, 300105, 300106, 300107, 300108, 300109, 300110};
        for (int e = 0; e < empAudits.length; e++) {
            String rolEmp = e < 3 ? "Encargado" : "Empleado";
            jdbcTemplate.update(
                "INSERT INTO BitacoraAuditoria (IdAuditoria, Accion, Detalles, DireccionIp, FechaHora, IdEmpleado, Modulo, NombreEmpleado, Rol) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                auditoriaSeq++, "CREAR_EMPLEADO", "Registró al colaborador '" + empAudits[e] + "' con ID #" + empIds[e] + " y puesto '" + rolEmp + "'.", "127.0.0.1", fechaInicio.atTime(6, 15 + e), 1, "EMPLEADOS", "Joaquin Garcia Ramos", "Gerente"
            );
        }

        // Surtido inicial completo (1 al 3 de Agosto)
        for (int pIdx = 0; pIdx < provData.length; pIdx++) {
            List<ProductoSeed> itemsProv = prodsPorProveedor.get(pIdx);
            if (itemsProv == null || itemsProv.isEmpty()) continue;

            String idP = idProveedores.get(pIdx);
            String nomP = provData[pIdx][0];
            LocalDate fIngreso = fechaInicio.plusDays(pIdx % 3);
            LocalTime hIngreso = LocalTime.of(7 + (pIdx % 4), (pIdx * 7) % 60);
            int receptor = (pIdx % 2 == 0) ? 1 : 200101;
            String nomReceptor = (receptor == 1) ? "Joaquin Garcia Ramos" : "Carlos Mendoza Silva";
            String rolReceptor = (receptor == 1) ? "Gerente" : "Encargado";

            jdbcTemplate.update(
                "INSERT INTO Compra (IdCompra, IdProveedor, FechaImpresion, HoraImpresion, TotalCompra, Notas) VALUES (?, ?, ?, ?, 0.00, ?)",
                compraSeq, idP, fIngreso, hIngreso, "Surtido inicial de catálogo para " + nomP
            );
            jdbcTemplate.update("INSERT INTO Obtiene (IdCompra, IdEmpleado) VALUES (?, ?)", compraSeq, receptor);

            BigDecimal totalC = BigDecimal.ZERO;
            for (ProductoSeed pr : itemsProv) {
                int cantInicial = 38 + random.nextInt(15); // Stock inicial sólido de 38 a 52 pz
                BigDecimal sub = pr.costo.multiply(BigDecimal.valueOf(cantInicial));
                totalC = totalC.add(sub);

                jdbcTemplate.update(
                    "INSERT INTO DetalleCompra (IdDetalleCompra, IdProducto, IdCompra, Cantidad, Precio) VALUES (?, ?, ?, ?, ?)",
                    detalleCompraSeq++, pr.idProducto, compraSeq, cantInicial, pr.costo
                );

                LocalDate fCad = fIngreso.plusMonths(18 + random.nextInt(18));
                jdbcTemplate.update(
                    "INSERT INTO Lote (IdLote, IdProducto, CantidadActual, FechaCaducidad) VALUES (?, ?, ?, ?)",
                    loteSeq++, pr.idProducto, cantInicial, fCad
                );
            }

            jdbcTemplate.update("UPDATE Compra SET TotalCompra = ? WHERE IdCompra = ?", totalC, compraSeq);

            jdbcTemplate.update(
                "INSERT INTO BitacoraAuditoria (IdAuditoria, Accion, Detalles, DireccionIp, FechaHora, IdEmpleado, Modulo, NombreEmpleado, Rol) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                auditoriaSeq++, "REGISTRAR_COMPRA_ABASTO", "Ingresó compra inicial #" + compraSeq + " con " + itemsProv.size() + " productos de " + nomP + " por $" + totalC.setScale(2, RoundingMode.HALF_UP) + ".", "192.168.1.15", fIngreso.atTime(hIngreso), receptor, "COMPRAS", nomReceptor, rolReceptor
            );
            compraSeq++;
        }

        // Resurtidos continuos de abastecimiento (quincenales y mensuales)
        int[] provsResurtido = {0, 2, 5, 6, 7, 9, 11, 13, 14, 16, 17, 20, 21, 22, 23, 25, 27, 28, 30, 33, 34, 35};
        LocalDate[] fechasResurtido = {fechaInicio.plusDays(17), fechaInicio.plusDays(32), fechaInicio.plusDays(44)};

        for (LocalDate fRes : fechasResurtido) {
            for (int pIdx : provsResurtido) {
                List<ProductoSeed> itemsProv = prodsPorProveedor.get(pIdx);
                if (itemsProv == null) continue;

                String idP = idProveedores.get(pIdx);
                String nomP = provData[pIdx][0];
                int receptor = 200101;

                jdbcTemplate.update(
                    "INSERT INTO Compra (IdCompra, IdProveedor, FechaImpresion, HoraImpresion, TotalCompra, Notas) VALUES (?, ?, ?, '09:15:00', 0.00, ?)",
                    compraSeq, idP, fRes, "Reabastecimiento de stock de alta rotación para " + nomP
                );
                jdbcTemplate.update("INSERT INTO Obtiene (IdCompra, IdEmpleado) VALUES (?, ?)", compraSeq, receptor);

                BigDecimal totalC = BigDecimal.ZERO;
                for (ProductoSeed pr : itemsProv) {
                    int cantExtra = 20 + random.nextInt(12);
                    BigDecimal sub = pr.costo.multiply(BigDecimal.valueOf(cantExtra));
                    totalC = totalC.add(sub);

                    jdbcTemplate.update(
                        "INSERT INTO DetalleCompra (IdDetalleCompra, IdProducto, IdCompra, Cantidad, Precio) VALUES (?, ?, ?, ?, ?)",
                        detalleCompraSeq++, pr.idProducto, compraSeq, cantExtra, pr.costo
                    );

                    LocalDate fCad = fRes.plusMonths(18 + random.nextInt(14));
                    jdbcTemplate.update(
                        "INSERT INTO Lote (IdLote, IdProducto, CantidadActual, FechaCaducidad) VALUES (?, ?, ?, ?)",
                        loteSeq++, pr.idProducto, cantExtra, fCad
                    );
                }

                jdbcTemplate.update("UPDATE Compra SET TotalCompra = ? WHERE IdCompra = ?", totalC, compraSeq);

                jdbcTemplate.update(
                    "INSERT INTO BitacoraAuditoria (IdAuditoria, Accion, Detalles, DireccionIp, FechaHora, IdEmpleado, Modulo, NombreEmpleado, Rol) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    auditoriaSeq++, "REGISTRAR_COMPRA_ABASTO", "Ingresó compra #" + compraSeq + " de resurtido (" + itemsProv.size() + " artículos de " + nomP + ") por $" + totalC.setScale(2, RoundingMode.HALF_UP) + ".", "192.168.1.15", fRes.atTime(9, 15), receptor, "COMPRAS", "Carlos Mendoza Silva", "Encargado"
                );
                compraSeq++;
            }
        }

        // 9. SIMULACIÓN DE VENTAS REALISTAS (80% Público General / 20% Clientes Registrados)
        // Tickets pequeños ($20-$80), medianos ($180-$500) y de mandado completo ($500-$1,400)
        LocalDate cursorFecha = fechaInicio;
        LocalDate fechaHoy = fechaFin;

        int ticketSeq = 1;
        int detalleVentaSeq = 1;
        int operacionCajaSeq = 1;

        // Lista de 25 productos que quedarán con stock bajo (2 a 4 pz) para activar el Asistente de Reorden
        List<Integer> prodsReordenBajoStock = List.of(
            1, 2, 3, 10, 11,   // Farmacia (Paracetamol, Ibuprofeno, Amoxicilina, Electrolit Fresa, Electrolit Manzana)
            41, 42, 57, 58, 60, // Bebidas/Botanas (Coca 600ml, Coca 2.5L, Sabritas Sal, Sabritas Adobadas, Cheetos)
            76, 77, 81, 93,     // Abarrotes (Arroz Verde Valle, Frijol Negro, Aceite 1-2-3, Atún Dolores)
            121, 122, 131,      // Panadería (Pan Blanco Bimbo, Pan Integral, Tortillinas)
            136, 137, 159, 160, // Lácteos (Leche Lala Entera, Deslactosada, Huevo San Juan 12pz, Huevo Bachoco 30pz)
            161, 173,           // Limpieza (Ariel 1kg, Papel Higiénico Pétalo)
            186, 199            // Frescos / Ferretería (Pechuga Pollo, Pilas Duracell AA)
        );

        while (!cursorFecha.isAfter(fechaHoy)) {
            boolean esHoy = false; // Todos los días simulados se cierran; no crear cierres pendientes.
            boolean esLunes = cursorFecha.getDayOfWeek() == DayOfWeek.MONDAY;
            int ticketsDelDia = esHoy ? 34 : (45 + random.nextInt(10));

            int c1 = 300101 + (cursorFecha.getDayOfYear() % 5);
            int c2 = 300106 + (cursorFecha.getDayOfYear() % 5);
            int[] cajerosTurno = {c1, c2};
            String[] nombresCajeros = {cajeros[(cursorFecha.getDayOfYear() % 5)][1], cajeros[5 + (cursorFecha.getDayOfYear() % 5)][1]};

            Map<Integer, BigDecimal> efectivoDiarioCajeros = new HashMap<>();
            efectivoDiarioCajeros.put(c1, BigDecimal.ZERO);
            efectivoDiarioCajeros.put(c2, BigDecimal.ZERO);

            for (int t = 0; t < ticketsDelDia; t++) {
                int cIndex = t % 2;
                int cajero = cajerosTurno[cIndex];
                LocalTime horaVenta = LocalTime.of(8 + (t * 13) / 60, (t * 19) % 60, (t * 7) % 60);

                // 80% Público General / 20% Clientes Registrados con enfriamiento
                boolean esPublico = true;
                String idCli = "1";

                if (random.nextDouble() < 0.20) {
                    for (int intento = 0; intento < 15; intento++) {
                        String cand = idClientes.get(random.nextInt(idClientes.size()));
                        LocalDate ult = ultimaCompraCliente.get(cand);
                        if (ult == null || ult.isBefore(cursorFecha.minusDays(4))) {
                            idCli = cand;
                            esPublico = false;
                            ultimaCompraCliente.put(cand, cursorFecha);
                            break;
                        }
                    }
                }

                // Generación de Arquetipos de Compra
                double arquetipoRnd = random.nextDouble();
                List<ProductoSeed> itemsSeleccionados = new ArrayList<>();
                List<Integer> cantidadesSeleccionadas = new ArrayList<>();

                if (arquetipoRnd < 0.40) {
                    // ARQUETIPO 1: Antojo / Rápido (40% de visitas: 1 o 2 artículos rápidos)
                    int cantProds = (random.nextDouble() < 0.35) ? 2 : 1;
                    for (int it = 0; it < cantProds; it++) {
                        itemsSeleccionados.add(prodsAntojo.get(random.nextInt(prodsAntojo.size())));
                        cantidadesSeleccionadas.add(1);
                    }
                } else if (arquetipoRnd < 0.60) {
                    // ARQUETIPO 2: Convivio / Fin de Semana (20% de visitas: 3 a 5 artículos con mayor volumen)
                    int cantProds = 3 + random.nextInt(3);
                    Collections.shuffle(prodsConvivio, random);
                    for (int it = 0; it < cantProds && it < prodsConvivio.size(); it++) {
                        ProductoSeed pr = prodsConvivio.get(it);
                        itemsSeleccionados.add(pr);
                        int cantPz = (pr.nombre.contains("Cerveza")) ? (2 + random.nextInt(4)) : (1 + random.nextInt(2));
                        cantidadesSeleccionadas.add(cantPz);
                    }
                } else if (arquetipoRnd < 0.75) {
                    // ARQUETIPO 3: Salud / Farmacia (15% de visitas: 1 a 3 artículos médicos)
                    int cantProds = 1 + random.nextInt(3);
                    Collections.shuffle(prodsFarmacia, random);
                    for (int it = 0; it < cantProds && it < prodsFarmacia.size(); it++) {
                        itemsSeleccionados.add(prodsFarmacia.get(it));
                        cantidadesSeleccionadas.add(1 + (random.nextDouble() < 0.25 ? 1 : 0));
                    }
                } else {
                    // ARQUETIPO 4: Mandado / Despensa Familiar (25% de visitas: 6 a 12 artículos variados)
                    int cantProds = 6 + random.nextInt(7);
                    Collections.shuffle(prodsMandado, random);
                    for (int it = 0; it < cantProds && it < prodsMandado.size(); it++) {
                        ProductoSeed pr = prodsMandado.get(it);
                        itemsSeleccionados.add(pr);
                        int cantPz = (pr.categoria.equals("Lácteos y Salchichonería") || pr.nombre.contains("Atún") || pr.nombre.contains("Pasta"))
                            ? (1 + random.nextInt(2))
                            : 1;
                        cantidadesSeleccionadas.add(cantPz);
                    }
                }

                BigDecimal totalVentaBruto = BigDecimal.ZERO;
                BigDecimal totalDescuento = BigDecimal.ZERO;
                List<DetalleTicketItem> listaDetalles = new ArrayList<>();

                for (int it = 0; it < itemsSeleccionados.size(); it++) {
                    ProductoSeed prod = itemsSeleccionados.get(it);
                    int pz = cantidadesSeleccionadas.get(it);

                    BigDecimal subtotalLinea = prod.precioInvitado.multiply(BigDecimal.valueOf(pz));
                    BigDecimal descLinea = BigDecimal.ZERO;

                    if (esLunes && esPublico) {
                        descLinea = subtotalLinea.multiply(new BigDecimal("0.15")).setScale(2, RoundingMode.HALF_UP);
                    }

                    BigDecimal subtotalFinal = subtotalLinea.subtract(descLinea);
                    totalVentaBruto = totalVentaBruto.add(subtotalFinal);
                    totalDescuento = totalDescuento.add(descLinea);

                    DetalleTicketItem dti = new DetalleTicketItem();
                    dti.idProducto = prod.idProducto;
                    dti.cantidad = pz;
                    dti.precio = prod.precioInvitado;
                    dti.descuento = descLinea;
                    dti.costo = prod.costo;
                    dti.tasaIva = prod.tasaIva;
                    listaDetalles.add(dti);

                    // Reducción real del lote sin llegar a negativos
                    jdbcTemplate.update(
                        "UPDATE Lote SET CantidadActual = GREATEST(0, CantidadActual - ?) WHERE IdProducto = ? AND CantidadActual > 0 LIMIT 1",
                        pz, prod.idProducto
                    );
                }

                BigDecimal totalFinalTicket = totalVentaBruto.setScale(2, RoundingMode.HALF_UP);

                String tipoPago;
                BigDecimal pEfectivo = BigDecimal.ZERO;
                BigDecimal pDebito = BigDecimal.ZERO;
                BigDecimal pPuntos = BigDecimal.ZERO;
                BigDecimal montoEntregado;

                double rndPago = random.nextDouble();
                if (!esPublico && puntosClientes.get(idCli).compareTo(totalFinalTicket) >= 0 && rndPago < 0.12) {
                    tipoPago = "Membresia";
                    pPuntos = totalFinalTicket;
                    montoEntregado = totalFinalTicket;
                    puntosClientes.put(idCli, puntosClientes.get(idCli).subtract(pPuntos));
                } else if (rndPago < 0.65) {
                    tipoPago = "Efectivo";
                    pEfectivo = totalFinalTicket;
                    // Monto entregado realista con billetes redondos
                    int redondeo = (totalFinalTicket.intValue() / 50 + 1) * 50;
                    montoEntregado = BigDecimal.valueOf(Math.max(redondeo, totalFinalTicket.doubleValue()));
                    efectivoDiarioCajeros.put(cajero, efectivoDiarioCajeros.get(cajero).add(pEfectivo));
                } else if (rndPago < 0.90) {
                    tipoPago = "Debito";
                    pDebito = totalFinalTicket;
                    montoEntregado = totalFinalTicket;
                } else {
                    tipoPago = "Mixto";
                    pEfectivo = totalFinalTicket.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
                    pDebito = totalFinalTicket.subtract(pEfectivo);
                    montoEntregado = pEfectivo.add(BigDecimal.valueOf(20));
                    efectivoDiarioCajeros.put(cajero, efectivoDiarioCajeros.get(cajero).add(pEfectivo));
                }

                if (!esPublico && pEfectivo.add(pDebito).compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal ganados = pEfectivo.add(pDebito).multiply(new BigDecimal("0.01")).setScale(2, RoundingMode.DOWN);
                    puntosClientes.put(idCli, puntosClientes.get(idCli).add(ganados));
                }

                jdbcTemplate.update(
                    "INSERT INTO ticket (IdTicket, IdCliente, idEmpleado, FechaImpresion, HoraImpresion, tipoPago, montoEntregado, pagoEfectivo, pagoDebito, pagoPuntos, totalVenta, descuentoTotal) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    ticketSeq, idCli, cajero, cursorFecha, horaVenta, tipoPago, montoEntregado, pEfectivo, pDebito, pPuntos, totalFinalTicket, totalDescuento
                );


                for (DetalleTicketItem d : listaDetalles) {
                    jdbcTemplate.update(
                        "INSERT INTO DetalleVenta (IdDetalleVenta, IdProducto, IdTicket, Cantidad, Precio, DescuentoAplicado, CostoCompra, TasaIva) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                        detalleVentaSeq++, d.idProducto, ticketSeq, d.cantidad, d.precio, d.descuento, d.costo, d.tasaIva
                    );
                }

                ticketSeq++;
            }

            // Cierres de caja y retiros de seguridad
            if (!esHoy) {
                for (int c = 0; c < 2; c++) {
                    int idCaj = cajerosTurno[c];
                    String nomCaj = nombresCajeros[c];
                    BigDecimal totalEfec = efectivoDiarioCajeros.get(idCaj);

                    if (totalEfec.compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal cierreMonto = totalEfec;
                        if (totalEfec.compareTo(new BigDecimal("5000.00")) >= 0) {
                            BigDecimal retiro = new BigDecimal("3000.00");
                            jdbcTemplate.update(
                                "INSERT INTO OperacionCaja (IdOperacionCaja, NombreOperacion, Fecha, Hora, Cantidad) VALUES (?, 'Retiro', ?, '16:00:00', ?)",
                                operacionCajaSeq, cursorFecha, retiro
                            );
                            jdbcTemplate.update("INSERT INTO Realiza (IdEmpleado, IdOperacionCaja) VALUES (?, ?)", idCaj, operacionCajaSeq);
                            operacionCajaSeq++;
                            cierreMonto = totalEfec.subtract(retiro);

                            jdbcTemplate.update(
                                "INSERT INTO BitacoraAuditoria (IdAuditoria, Accion, Detalles, DireccionIp, FechaHora, IdEmpleado, Modulo, NombreEmpleado, Rol) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                                auditoriaSeq++, "RETIRO_CAJA", "Realizó un retiro de efectivo por $3000.00 motivo: Retiro de Seguridad.", "192.168.1.10", cursorFecha.atTime(16, 0), idCaj, "CAJA", nomCaj, "Empleado"
                            );
                            jdbcTemplate.update(
                                "INSERT INTO BitacoraAuditoria (IdAuditoria, Accion, Detalles, DireccionIp, FechaHora, IdEmpleado, Modulo, NombreEmpleado, Rol) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                                auditoriaSeq++, "AUTORIZACION_RFID_CAJA", "Validó exitosamente una autorización de caja mediante tarjeta física RFID.", "192.168.1.10", cursorFecha.atTime(15, 59), 200101, "CAJA", "Carlos Mendoza Silva", "Encargado"
                            );
                        }

                        jdbcTemplate.update(
                            "INSERT INTO OperacionCaja (IdOperacionCaja, NombreOperacion, Fecha, Hora, Cantidad) VALUES (?, 'Cierre Caja', ?, '22:00:00', ?)",
                            operacionCajaSeq, cursorFecha, cierreMonto
                        );
                        jdbcTemplate.update("INSERT INTO Realiza (IdEmpleado, IdOperacionCaja) VALUES (?, ?)", idCaj, operacionCajaSeq);
                        operacionCajaSeq++;
                    }
                }

                if (cursorFecha.getDayOfWeek() == DayOfWeek.FRIDAY) {
                    jdbcTemplate.update(
                        "INSERT INTO BitacoraAuditoria (IdAuditoria, Accion, Detalles, DireccionIp, FechaHora, IdEmpleado, Modulo, NombreEmpleado, Rol) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        auditoriaSeq++, "GENERAR_PDF_INVENTARIO", "Generó y descargó el reporte de auditoría física de inventario en PDF.", "127.0.0.1", cursorFecha.atTime(21, 0), 1, "REPORTES", "Joaquin Garcia Ramos", "Gerente"
                    );
                }
                if (cursorFecha.getDayOfMonth() == 10 || cursorFecha.getDayOfMonth() == 25) {
                    ProductoSeed pr = catalogo.get(random.nextInt(catalogo.size()));
                    jdbcTemplate.update(
                        "INSERT INTO BitacoraAuditoria (IdAuditoria, Accion, Detalles, DireccionIp, FechaHora, IdEmpleado, Modulo, NombreEmpleado, Rol) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        auditoriaSeq++, "AJUSTE_MERMA", "Dio de baja 1 pz del lote #" + (1 + random.nextInt(20)) + " (Producto: " + pr.nombre + ") por motivo: 'Daño / Merma Física'.", "192.168.1.15", cursorFecha.atTime(11, 40), 200101, "INVENTARIO", "Carlos Mendoza Silva", "Encargado"
                    );
                }
            } else {
                // Registro de hoy
                jdbcTemplate.update(
                    "INSERT INTO OperacionCaja (IdOperacionCaja, NombreOperacion, Fecha, Hora, Cantidad) VALUES (?, 'Retiro', ?, '12:30:00', 500.00)",
                    operacionCajaSeq, fechaHoy
                );
                jdbcTemplate.update("INSERT INTO Realiza (IdEmpleado, IdOperacionCaja) VALUES (?, ?)", 300101, operacionCajaSeq);
                operacionCajaSeq++;
                jdbcTemplate.update(
                    "INSERT INTO BitacoraAuditoria (IdAuditoria, Accion, Detalles, DireccionIp, FechaHora, IdEmpleado, Modulo, NombreEmpleado, Rol) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    auditoriaSeq++, "RETIRO_CAJA", "Realizó un retiro de efectivo por $500.00 motivo: Retiro de Mostrador.", "192.168.1.10", fechaHoy.atTime(12, 30), 300101, "CAJA", "Ana Paula Dominguez Vega", "Empleado"
                );
            }

            cursorFecha = cursorFecha.plusDays(1);
        }

        // 10. CALIBRACIÓN FINAL DEL STOCK:
        // Asegura que NINGÚN producto quede en 0, y que exactamente los 25 candidatos tengan stock bajo (2 a 4 pz)
        for (ProductoSeed p : catalogo) {
            Integer stockActual = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(CantidadActual), 0) FROM Lote WHERE IdProducto = ?",
                Integer.class, p.idProducto
            );

            if (prodsReordenBajoStock.contains(p.idProducto)) {
                int stockBajo = 2 + (p.idProducto % 3); // 2, 3 o 4 piezas
                jdbcTemplate.update("UPDATE Lote SET CantidadActual = 0 WHERE IdProducto = ?", p.idProducto);
                jdbcTemplate.update(
                    "UPDATE Lote SET CantidadActual = ? WHERE IdProducto = ? LIMIT 1",
                    stockBajo, p.idProducto
                );
            } else if (stockActual == null || stockActual <= 0) {
                int stockSano = 16 + (p.idProducto % 14); // 16 a 29 piezas
                jdbcTemplate.update(
                    "UPDATE Lote SET CantidadActual = ? WHERE IdProducto = ? LIMIT 1",
                    stockSano, p.idProducto
                );
            }
        }

        // 11. Actualizar puntos finales acumulados
        for (Map.Entry<String, BigDecimal> entry : puntosClientes.entrySet()) {
            jdbcTemplate.update("UPDATE Cliente SET Puntos = ? WHERE IdCliente = ?", entry.getValue().setScale(2, RoundingMode.DOWN), entry.getKey());
        }



        resumen.put("status", "SUCCESS");
        resumen.put("mensaje", "Ecosistema comercial poblado exitosamente con arquetipos de compra realistas y cero productos en stock 0.");
        resumen.put("proveedoresGenerados", provData.length);
        resumen.put("productosCatalogados", catalogo.size());
        resumen.put("productosConStockBajoParaReorden", prodsReordenBajoStock.size());
        resumen.put("clientesRegistrados", idClientes.size() + 1);
        resumen.put("empleadosCreados", 14);
        resumen.put("ordenesCompra", compraSeq - 1);
        resumen.put("ticketsVentaGenerados", ticketSeq - 1);
        resumen.put("detallesVentaGenerados", detalleVentaSeq - 1);
        resumen.put("operacionesCajaGeneradas", operacionCajaSeq - 1);
        resumen.put("registrosAuditoriaGenerados", auditoriaSeq - 1);
        return resumen;
    }

    private static class ProductoSeed {
        int idProducto;
        int provIndex;
        String nombre, concentracion, presentacion, envase, categoria, descripcion, codigoBarras, subCat;
        char receta;
        BigDecimal precioInvitado, precioEmpleado, costo, margen, tasaIva;

        public ProductoSeed(int provIdx, String n, String c, String p, String e, String cat, String ds, String bar, char r, double pInv, double cst, double iva, String sub) {
            this.provIndex = provIdx;
            this.nombre = n; this.concentracion = c; this.presentacion = p; this.envase = e;
            this.categoria = cat; this.descripcion = ds; this.codigoBarras = bar; this.receta = r;
            this.precioInvitado = BigDecimal.valueOf(pInv).setScale(2, RoundingMode.HALF_UP);
            this.precioEmpleado = this.precioInvitado.multiply(new BigDecimal("0.95")).setScale(2, RoundingMode.HALF_UP);
            this.costo = BigDecimal.valueOf(cst).setScale(2, RoundingMode.HALF_UP);
            this.margen = this.precioInvitado.subtract(this.costo).setScale(2, RoundingMode.HALF_UP);
            this.tasaIva = BigDecimal.valueOf(iva).setScale(2, RoundingMode.HALF_UP);
            this.subCat = sub;
        }
    }

    private static class DetalleTicketItem {
        int idProducto;
        int cantidad;
        BigDecimal precio, descuento, costo, tasaIva;
    }

    private List<ProductoSeed> generarProductosCatalogo() {
        List<ProductoSeed> list = new ArrayList<>();

        // FARMACIA (40) - IVA 0% (Proveedores 0: Nadro, 1: Marzam, 2: Pisa, 3: Bayer, 4: Pfizer)
        list.add(new ProductoSeed(0, "Paracetamol Genérico", "500 mg", "Tableta", "Caja", "Farmacia", "Analgésico y antipirético para dolor y fiebre", "7501055300076", 'N', 32.00, 18.50, 0.00, "Analgésico"));
        list.add(new ProductoSeed(0, "Ibuprofeno Actrom", "400 mg", "Tableta", "Caja", "Farmacia", "Antiinflamatorio y analgésico muscular", "7501030491024", 'N', 48.00, 27.00, 0.00, "Antiinflamatorio, Analgésico"));
        list.add(new ProductoSeed(0, "Amoxicilina Sanfer", "500 mg", "Cápsula", "Caja", "Farmacia", "Antibiótico para vías respiratorias", "7501008044231", 'S', 85.00, 52.00, 0.00, "Antibiótico"));
        list.add(new ProductoSeed(0, "Loratadina Clarityne", "10 mg", "Tableta", "Caja", "Farmacia", "Antihistamínico para alergias y rinitis", "7501011167890", 'N', 38.00, 21.00, 0.00, "Antihistamínico"));
        list.add(new ProductoSeed(0, "Omeprazol Ome-P", "20 mg", "Cápsula", "Frasco", "Farmacia", "Antiulceroso gástrico e inhibidor de bomba", "7502223456789", 'N', 55.00, 31.00, 0.00, "Antiulceroso, Gastrointestinal"));
        list.add(new ProductoSeed(0, "Ambroxol Mucosolvan", "120 ml", "Frasco", "Frasco", "Farmacia", "Mucolítico para expulsión de flemas", "7506195123456", 'N', 64.00, 37.00, 0.00, "Mucolítico, Antitusivo"));
        list.add(new ProductoSeed(0, "Salbutamol Ventolin", "100 mcg", "Pieza", "Inhalador", "Farmacia", "Broncodilatador para crisis de asma", "7503001234567", 'S', 110.00, 68.00, 0.00, "Broncodilatador"));
        list.add(new ProductoSeed(0, "Metformina Dabex", "850 mg", "Tableta", "Caja", "Farmacia", "Antidiabético normoglucemiante", "7501123456701", 'S', 75.00, 43.00, 0.00, "Antidiabético"));
        list.add(new ProductoSeed(0, "Losartán Cozaar", "50 mg", "Tableta", "Caja", "Farmacia", "Antihipertensivo regulador de presión", "7501234567818", 'S', 92.00, 55.00, 0.00, "Antihipertensivo"));
        list.add(new ProductoSeed(2, "Electrolit Fresa", "625 ml", "Botella", "Botella", "Farmacia", "Suero oral rehidratante con electrolitos", "7501345678925", 'N', 32.00, 21.00, 0.00, "Suplemento"));
        list.add(new ProductoSeed(2, "Electrolit Manzana", "625 ml", "Botella", "Botella", "Farmacia", "Suero oral sabor manzana fresca", "7501456789032", 'N', 32.00, 21.00, 0.00, "Suplemento"));
        list.add(new ProductoSeed(2, "Electrolit Coco", "625 ml", "Botella", "Botella", "Farmacia", "Solución electrolítica sabor coco natural", "7501567890149", 'N', 32.00, 21.00, 0.00, "Suplemento"));
        list.add(new ProductoSeed(1, "Alcohol Antiséptico Jaloma 70%", "500 ml", "Botella", "Botella", "Farmacia", "Alcohol desnaturalizado para curación", "7501678901256", 'N', 26.00, 15.50, 0.00, "Material de Curación"));
        list.add(new ProductoSeed(1, "Gasas Estériles Protec", "10 pz", "Paquete", "Empaque", "Farmacia", "Gasas de algodón absorbente 10x10 cm", "7501789012363", 'N', 22.00, 12.00, 0.00, "Material de Curación"));
        list.add(new ProductoSeed(1, "Venda Elástica LeRoy 10 cm", "1 pz", "Pieza", "Empaque", "Farmacia", "Venda elástica de compresión media", "7501890123470", 'N', 24.00, 13.00, 0.00, "Material de Curación"));
        list.add(new ProductoSeed(1, "Agua Oxigenada Jaloma", "250 ml", "Botella", "Botella", "Farmacia", "Desinfectante de heridas y raspaduras", "7501901234587", 'N', 19.00, 10.50, 0.00, "Material de Curación"));
        list.add(new ProductoSeed(1, "Algodón Absorbente Zuum", "100 g", "Bolsa", "Bolsa", "Farmacia", "Algodón plisado puro de alta suavidad", "7502012345694", 'N', 29.00, 16.50, 0.00, "Material de Curación"));
        list.add(new ProductoSeed(1, "Curitas Clásicas Hansaplast", "20 pz", "Caja", "Caja", "Farmacia", "Tiras adhesivas resistentes al agua", "7502123456700", 'N', 26.00, 14.50, 0.00, "Material de Curación"));
        list.add(new ProductoSeed(0, "Naproxeno Flanax", "550 mg", "Tableta", "Caja", "Farmacia", "Antiinflamatorio potente para dolor fuerte", "7502234567817", 'N', 58.00, 34.00, 0.00, "Antiinflamatorio, Analgésico"));
        list.add(new ProductoSeed(0, "Ketorolaco Dolac Sublingual", "30 mg", "Tableta", "Caja", "Farmacia", "Analgésico sublingual de acción inmediata", "7502345678924", 'S', 98.00, 58.00, 0.00, "Analgésico"));
        list.add(new ProductoSeed(3, "Ciprofloxacino Bayer", "500 mg", "Tableta", "Caja", "Farmacia", "Antibacteriano fluoroquinolona", "7502456789031", 'S', 120.00, 74.00, 0.00, "Antibiótico"));
        list.add(new ProductoSeed(4, "Azitromicina Azitrocin", "500 mg", "Tableta", "Caja", "Farmacia", "Antibiótico macrólido respiratorio", "7502567890148", 'S', 140.00, 85.00, 0.00, "Antibiótico"));
        list.add(new ProductoSeed(0, "Diclofenaco Voltaren Gel", "60 g", "Tubo", "Empaque", "Farmacia", "Gel antiinflamatorio para esguinces", "7502678901255", 'N', 72.00, 42.00, 0.00, "Antiinflamatorio"));
        list.add(new ProductoSeed(0, "Dextrometorfano Bisolvon", "120 ml", "Frasco", "Frasco", "Farmacia", "Jarabe antitusígeno para tos seca", "7502789012362", 'N', 62.00, 36.00, 0.00, "Antitusivo"));
        list.add(new ProductoSeed(0, "Ranitidina Ranisen", "150 mg", "Tableta", "Caja", "Farmacia", "Protector gástrico y antiácido", "7502890123479", 'N', 44.00, 25.00, 0.00, "Antiulceroso"));
        list.add(new ProductoSeed(0, "Complejo B Bedoyecta", "30 cap", "Caja", "Caja", "Farmacia", "Suplemento multivitamínico neurotrófico", "7502901234586", 'N', 115.00, 72.00, 0.00, "Suplemento"));
        list.add(new ProductoSeed(3, "Redoxon Vitamina C Efervescente", "10 tab", "Tubo", "Empaque", "Farmacia", "Ácido ascórbico 1g defensas", "7503012345693", 'N', 80.00, 48.00, 0.00, "Suplemento"));
        list.add(new ProductoSeed(3, "Canesten V Crema Clotrimazol", "30 g", "Tubo", "Caja", "Farmacia", "Tratamiento antimicótico ginecológico", "7503123456709", 'N', 74.00, 43.50, 0.00, "Antifúngico"));
        list.add(new ProductoSeed(3, "Ting Crema Miconazol", "20 g", "Tubo", "Empaque", "Farmacia", "Antimicótico para pie de atleta", "7503234567816", 'N', 52.00, 30.00, 0.00, "Antifúngico, Dermatológico"));
        list.add(new ProductoSeed(0, "Plasil Metoclopramida", "10 mg", "Tableta", "Caja", "Farmacia", "Antiemético para náuseas y vómito", "7503345678923", 'N', 39.00, 22.50, 0.00, "Antiemético, Gastrointestinal"));
        list.add(new ProductoSeed(3, "Aspirina Protect", "100 mg", "Tableta", "Caja", "Farmacia", "Ácido acetilsalicílico cardioprotector", "7503456789030", 'N', 65.00, 39.00, 0.00, "Anticoagulante"));
        list.add(new ProductoSeed(0, "Loperamida Imodium", "2 mg", "Tableta", "Caja", "Farmacia", "Antidiarreico regulador intestinal", "7503567890147", 'N', 36.00, 20.00, 0.00, "Gastrointestinal"));
        list.add(new ProductoSeed(0, "Pepto-Bismol Masticable", "24 tab", "Caja", "Caja", "Farmacia", "Subsalicilato de bismuto acidez y diarrea", "7503678901254", 'N', 70.00, 42.00, 0.00, "Gastrointestinal"));
        list.add(new ProductoSeed(1, "Micropore 3M Blanco", "1 pz", "Pieza", "Empaque", "Farmacia", "Cinta médica hipoalergénica suave", "7503789012361", 'N', 28.00, 16.00, 0.00, "Material de Curación"));
        list.add(new ProductoSeed(1, "Termómetro Digital Prinsel", "1 pz", "Pieza", "Empaque", "Farmacia", "Medición rápida de temperatura corporal", "7503890123478", 'N', 68.00, 40.00, 0.00, "Material de Curación"));
        list.add(new ProductoSeed(2, "Jeringa Desechable 5 ml", "1 pz", "Pieza", "Empaque", "Farmacia", "Jeringa hipodérmica con aguja estéril", "7503901234585", 'N', 7.50, 3.50, 0.00, "Material de Curación"));
        list.add(new ProductoSeed(2, "Jeringa Desechable 3 ml", "1 pz", "Pieza", "Empaque", "Farmacia", "Jeringa con aguja fina esterilizada", "7504012345692", 'N', 7.00, 3.20, 0.00, "Material de Curación"));
        list.add(new ProductoSeed(1, "Cubrebocas Tricapa Plisado", "50 pz", "Caja", "Caja", "Farmacia", "Mascarilla quirúrgica con filtro meltblown", "7504123456708", 'N', 45.00, 22.00, 0.00, "Material de Curación"));
        list.add(new ProductoSeed(1, "Gel Antibacterial Jaloma", "500 ml", "Botella", "Botella", "Farmacia", "Alcohol en gel desinfectante 70% aloe", "7504234567815", 'N', 35.00, 19.00, 0.00, "Material de Curación"));
        list.add(new ProductoSeed(0, "Corticosteroide Hidrocortisona", "30 g", "Tubo", "Empaque", "Farmacia", "Crema dérmica calmante para dermatitis", "7504345678922", 'S', 56.00, 32.00, 0.00, "Corticosteroide, Dermatológico"));

        // BEBIDAS Y BOTANAS (35) - IVA 16% (6: Coca-Cola, 7: Sabritas, 8: Barcel, 9: Jumex, 10: Peñafiel, 11: Modelo, 12: Heineken, 43: Allende)
        list.add(new ProductoSeed(6, "Coca-Cola Regular 600 ml", "600 ml", "Botella", "Botella", "Bebidas y Botanas", "Refresco de cola carbonatado", "7501055301011", 'N', 20.00, 14.20, 0.16, null));
        list.add(new ProductoSeed(6, "Coca-Cola Regular 2.5 L", "2.5 L", "Botella", "Botella", "Bebidas y Botanas", "Refresco familiar de cola", "7501055301028", 'N', 44.00, 32.50, 0.16, null));
        list.add(new ProductoSeed(6, "Coca-Cola Sin Azúcar 600 ml", "600 ml", "Botella", "Botella", "Bebidas y Botanas", "Refresco de cola cero calorías", "7501055301035", 'N', 20.00, 14.20, 0.16, null));
        list.add(new ProductoSeed(6, "Sprite Lima-Limón 600 ml", "600 ml", "Botella", "Botella", "Bebidas y Botanas", "Refresco carbonatado sabor lima limón", "7501055301042", 'N', 19.00, 13.50, 0.16, null));
        list.add(new ProductoSeed(6, "Fanta Naranja 600 ml", "600 ml", "Botella", "Botella", "Bebidas y Botanas", "Refresco carbonatado sabor naranja", "7501055301059", 'N', 19.00, 13.50, 0.16, null));
        list.add(new ProductoSeed(6, "Sidral Mundet 600 ml", "600 ml", "Botella", "Botella", "Bebidas y Botanas", "Refresco tradicional sabor manzana", "7501055301066", 'N', 19.00, 13.50, 0.16, null));
        list.add(new ProductoSeed(6, "Agua Purificada Ciel 1 L", "1 L", "Botella", "Botella", "Bebidas y Botanas", "Agua purificada sin gas baja en sodio", "7501055301073", 'N', 15.00, 9.00, 0.16, null));
        list.add(new ProductoSeed(6, "Agua Purificada Ciel 5 L", "5 L", "Botella", "Botella", "Bebidas y Botanas", "Garrafa de agua natural sin sales", "7501055301080", 'N', 38.00, 25.00, 0.16, null));
        list.add(new ProductoSeed(10, "Agua Mineral Peñafiel 600 ml", "600 ml", "Botella", "Botella", "Bebidas y Botanas", "Agua mineralizada de manantial", "7501055301097", 'N', 18.00, 12.00, 0.16, null));
        list.add(new ProductoSeed(10, "Agua Mineral Topo Chico Vidrio", "355 ml", "Botella", "Botella", "Bebidas y Botanas", "Agua mineral gasificada premium", "7501055301103", 'N', 25.00, 16.50, 0.16, null));
        list.add(new ProductoSeed(9, "Jugo Del Valle Manzana 1 L", "1 L", "Tetrapack", "Caja", "Bebidas y Botanas", "Jugo néctar clarificado de manzana", "7501055301110", 'N', 29.00, 19.50, 0.16, null));
        list.add(new ProductoSeed(9, "Jugo Del Valle Naranja 1 L", "1 L", "Tetrapack", "Caja", "Bebidas y Botanas", "Jugo de naranja pasteurizado con pulpa", "7501055301127", 'N', 29.00, 19.50, 0.16, null));
        list.add(new ProductoSeed(9, "Jugo Jumex Durazno 1 L", "1 L", "Lata", "Lata", "Bebidas y Botanas", "Néctar de durazno clásico en lata", "7501055301134", 'N', 30.00, 20.00, 0.16, null));
        list.add(new ProductoSeed(9, "Té Verde Arizona Ginseng", "680 ml", "Lata", "Lata", "Bebidas y Botanas", "Té verde preparado con miel natural", "7501055301141", 'N', 23.00, 15.00, 0.16, null));
        list.add(new ProductoSeed(9, "Monster Energy Original", "473 ml", "Lata", "Lata", "Bebidas y Botanas", "Bebida energizante taurina y cafeína", "7501055301158", 'N', 46.00, 31.50, 0.16, null));
        list.add(new ProductoSeed(9, "Red Bull Energy Drink", "250 ml", "Lata", "Lata", "Bebidas y Botanas", "Bebida estimulante revitalizante", "7501055301165", 'N', 49.00, 33.50, 0.16, null));
        list.add(new ProductoSeed(7, "Papas Sabritas Sal 105 g", "105 g", "Bolsa", "Empaque", "Bebidas y Botanas", "Papas fritas con sal de grano", "7501055301172", 'N', 36.00, 25.00, 0.16, null));
        list.add(new ProductoSeed(7, "Papas Sabritas Adobadas 105 g", "105 g", "Bolsa", "Empaque", "Bebidas y Botanas", "Papas fritas sabor adobo mexicano", "7501055301189", 'N', 36.00, 25.00, 0.16, null));
        list.add(new ProductoSeed(7, "Doritos Nacho 146 g", "146 g", "Bolsa", "Empaque", "Bebidas y Botanas", "Totopos de maíz nixtamalizado con queso", "7501055301196", 'N', 38.00, 26.50, 0.16, null));
        list.add(new ProductoSeed(7, "Ruffles Queso 120 g", "120 g", "Bolsa", "Empaque", "Bebidas y Botanas", "Papas onduladas sabor queso suave", "7501055301202", 'N', 36.00, 25.00, 0.16, null));
        list.add(new ProductoSeed(7, "Cheetos Torciditos 145 g", "145 g", "Bolsa", "Empaque", "Bebidas y Botanas", "Botana de maíz inflado sabor queso picante", "7501055301219", 'N', 33.00, 22.50, 0.16, null));
        list.add(new ProductoSeed(7, "Tostitos Salsa Verde 150 g", "150 g", "Bolsa", "Empaque", "Bebidas y Botanas", "Totopos de maíz con sabor a tomate verde", "7501055301226", 'N', 39.00, 27.00, 0.16, null));
        list.add(new ProductoSeed(7, "Fritos Sal y Limón 160 g", "160 g", "Bolsa", "Empaque", "Bebidas y Botanas", "Tiras fritas de maíz con sal y limón", "7501055301233", 'N', 31.00, 21.50, 0.16, null));
        list.add(new ProductoSeed(8, "Takis Fuego Barcel", "140 g", "Bolsa", "Empaque", "Bebidas y Botanas", "Tacos de maíz enrollados chile y limón", "7501055301240", 'N', 36.00, 24.50, 0.16, null));
        list.add(new ProductoSeed(8, "Chips Jalapeño Barcel", "100 g", "Bolsa", "Empaque", "Bebidas y Botanas", "Papas artesanales crujientes con jalapeño", "7501055301257", 'N', 37.00, 25.50, 0.16, null));
        list.add(new ProductoSeed(7, "Cacahuates Mafer Salados", "160 g", "Bolsa", "Empaque", "Bebidas y Botanas", "Cacahuate tostado seleccionado", "7501055301264", 'N', 35.00, 24.00, 0.16, null));
        list.add(new ProductoSeed(8, "Cacahuates Karate Japoneses", "150 g", "Bolsa", "Empaque", "Bebidas y Botanas", "Cacahuate con costra crujiente de soya", "7501055301271", 'N', 25.00, 17.00, 0.16, null));
        list.add(new ProductoSeed(11, "Cerveza Corona Extra Lata", "355 ml", "Lata", "Lata", "Bebidas y Botanas", "Cerveza clara tipo pilsner 4.5% alc.", "7501055301288", 'N', 23.00, 16.00, 0.16, null));
        list.add(new ProductoSeed(11, "Cerveza Victoria Lata", "355 ml", "Lata", "Lata", "Bebidas y Botanas", "Cerveza tipo vienna ambarina tradicional", "7501055301295", 'N', 23.00, 16.00, 0.16, null));
        list.add(new ProductoSeed(11, "Cerveza Modelo Especial", "355 ml", "Lata", "Lata", "Bebidas y Botanas", "Cerveza clara de malta premium", "7501055301301", 'N', 25.00, 17.50, 0.16, null));
        list.add(new ProductoSeed(11, "Cerveza Negra Modelo", "355 ml", "Botella", "Botella", "Bebidas y Botanas", "Cerveza oscura tipo munich caramelo", "7501055301318", 'N', 27.00, 18.80, 0.16, null));
        list.add(new ProductoSeed(11, "Cerveza Michelob Ultra", "355 ml", "Lata", "Lata", "Bebidas y Botanas", "Cerveza light baja en carbohidratos 4.2%", "7501055301325", 'N', 26.00, 18.00, 0.16, null));
        list.add(new ProductoSeed(12, "Cerveza Heineken Original", "355 ml", "Lata", "Lata", "Bebidas y Botanas", "Cerveza europea lager premium pura malta", "7501055301332", 'N', 27.00, 19.00, 0.16, null));
        list.add(new ProductoSeed(12, "Cerveza Tecate Light", "355 ml", "Lata", "Lata", "Bebidas y Botanas", "Cerveza clara ligera refrescante", "7501055301349", 'N', 22.00, 15.00, 0.16, null));
        list.add(new ProductoSeed(12, "Cerveza Bohemia Clásica", "355 ml", "Botella", "Botella", "Bebidas y Botanas", "Cerveza dorada aromática con lúpulo bohemio", "7501055301356", 'N', 28.00, 19.50, 0.16, null));

        // ABARROTES (45) - IVA 16% (13: Verde Valle, 14: Nutrioli, 15: La Fina, 16: Herdez, 17: La Costeña, 18: McCormick, 19: Gruma, 20: Nestlé, 21: Gamesa, 44: Altea)
        list.add(new ProductoSeed(13, "Arroz Súper Extra Verde Valle", "1 kg", "Bolsa", "Bolsa", "Abarrotes", "Arroz grano largo pulido de calidad", "7501030401016", 'N', 39.00, 27.00, 0.16, null));
        list.add(new ProductoSeed(13, "Frijol Negro Verde Valle", "1 kg", "Bolsa", "Bolsa", "Abarrotes", "Frijol negro seleccionado cocción pareja", "7501030401023", 'N', 47.00, 33.00, 0.16, null));
        list.add(new ProductoSeed(13, "Frijol Pinto Verde Valle", "1 kg", "Bolsa", "Bolsa", "Abarrotes", "Frijol pinto michoacano suave", "7501030401030", 'N', 45.00, 31.00, 0.16, null));
        list.add(new ProductoSeed(13, "Lentejas Verde Valle", "500 g", "Bolsa", "Bolsa", "Abarrotes", "Lentejas ricas en hierro seleccionadas", "7501030401047", 'N', 30.00, 20.00, 0.16, null));
        list.add(new ProductoSeed(13, "Garbanzo Verde Valle", "500 g", "Bolsa", "Bolsa", "Abarrotes", "Garbanzo para caldos y guisados", "7501030401054", 'N', 32.00, 21.50, 0.16, null));
        list.add(new ProductoSeed(14, "Aceite Vegetal 1-2-3", "1 L", "Botella", "Botella", "Abarrotes", "Aceite comestible puro soya y canola", "7501030401061", 'N', 46.00, 33.00, 0.16, null));
        list.add(new ProductoSeed(14, "Aceite Nutrioli Puro de Soya", "850 ml", "Botella", "Botella", "Abarrotes", "Aceite 100% soya con omegas 3 y 6", "7501030401078", 'N', 53.00, 38.00, 0.16, null));
        list.add(new ProductoSeed(14, "Aceite Capullo de Canola", "840 ml", "Botella", "Botella", "Abarrotes", "Aceite puro de canola cardiosaludable", "7501030401085", 'N', 57.00, 40.00, 0.16, null));
        list.add(new ProductoSeed(15, "Azúcar Morena Caña Zulka", "1 kg", "Bolsa", "Bolsa", "Abarrotes", "Azúcar natural de caña morena", "7501030401092", 'N', 33.00, 22.50, 0.16, null));
        list.add(new ProductoSeed(15, "Azúcar Blanca Refinada", "1 kg", "Bolsa", "Bolsa", "Abarrotes", "Azúcar refinada pura blanca", "7501030401108", 'N', 35.00, 24.00, 0.16, null));
        list.add(new ProductoSeed(15, "Sal Yodada La Fina", "1 kg", "Bolsa", "Bolsa", "Abarrotes", "Sal fina de mesa con flúor", "7501030401115", 'N', 18.00, 11.50, 0.16, null));
        list.add(new ProductoSeed(44, "Atún Dolores en Agua", "140 g", "Lata", "Lata", "Abarrotes", "Lomo de atún aleta amarilla en agua", "7501030401122", 'N', 23.00, 15.50, 0.16, null));
        list.add(new ProductoSeed(44, "Atún Dolores en Aceite", "140 g", "Lata", "Lata", "Abarrotes", "Lomo de atún en aceite vegetal", "7501030401139", 'N', 23.00, 15.50, 0.16, null));
        list.add(new ProductoSeed(44, "Sardinas Guaymex en Tomate", "425 g", "Lata", "Lata", "Abarrotes", "Sardina del pacífico en salsa roja", "7501030401146", 'N', 36.00, 24.00, 0.16, null));
        list.add(new ProductoSeed(18, "Mayonesa McCormick con Limón", "390 g", "Frasco", "Frasco", "Abarrotes", "Mayonesa con jugo de limones tradicional", "7501030401153", 'N', 50.00, 34.50, 0.16, null));
        list.add(new ProductoSeed(18, "Mostaza McCormick Clásica", "210 g", "Frasco", "Frasco", "Abarrotes", "Mostaza preparada sazonada", "7501030401160", 'N', 22.00, 14.00, 0.16, null));
        list.add(new ProductoSeed(17, "Salsa Catsup La Costeña", "320 g", "Frasco", "Frasco", "Abarrotes", "Salsa de tomate condimentada dulce", "7501030401177", 'N', 24.00, 15.50, 0.16, null));
        list.add(new ProductoSeed(17, "Chiles Jalapeños La Costeña", "220 g", "Lata", "Lata", "Abarrotes", "Jalapeños enteros en vinagre escabeche", "7501030401184", 'N', 19.00, 12.00, 0.16, null));
        list.add(new ProductoSeed(17, "Chiles Chipotles La Costeña", "220 g", "Lata", "Lata", "Abarrotes", "Chiles secos adobados dulces", "7501030401191", 'N', 26.00, 17.00, 0.16, null));
        list.add(new ProductoSeed(16, "Salsa Huichol Tradicional", "190 g", "Botella", "Botella", "Abarrotes", "Salsa picante de chile cascabel", "7501030401207", 'N', 17.00, 10.50, 0.16, null));
        list.add(new ProductoSeed(16, "Salsa Botanera Clásica", "370 g", "Botella", "Botella", "Abarrotes", "Salsa líquida para botanas y tacos", "7501030401214", 'N', 19.00, 12.00, 0.16, null));
        list.add(new ProductoSeed(17, "Puré de Tomate Del Fuerte", "210 g", "Tetrapack", "Caja", "Abarrotes", "Pasta sazonada de tomate lista para cocinar", "7501030401221", 'N', 13.00, 8.00, 0.16, null));
        list.add(new ProductoSeed(44, "Pasta Espagueti La Moderna", "200 g", "Bolsa", "Bolsa", "Abarrotes", "Pasta de sémola de trigo fortificada", "7501030401238", 'N', 12.00, 7.50, 0.16, null));
        list.add(new ProductoSeed(44, "Pasta Codo No. 2 La Moderna", "200 g", "Bolsa", "Bolsa", "Abarrotes", "Pasta corta para sopa y ensaladas", "7501030401245", 'N', 12.00, 7.50, 0.16, null));
        list.add(new ProductoSeed(44, "Pasta Fideo No. 1 La Moderna", "200 g", "Bolsa", "Bolsa", "Abarrotes", "Fideo delgado para sopa caldosa", "7501030401252", 'N', 12.00, 7.50, 0.16, null));
        list.add(new ProductoSeed(44, "Pasta Pluma Rigate La Moderna", "200 g", "Bolsa", "Bolsa", "Abarrotes", "Pasta tipo penne estriada", "7501030401269", 'N', 12.00, 7.50, 0.16, null));
        list.add(new ProductoSeed(19, "Harina de Trigo Selecta", "1 kg", "Bolsa", "Bolsa", "Abarrotes", "Harina de trigo extrablanca para hornear", "7501030401276", 'N', 25.00, 16.00, 0.16, null));
        list.add(new ProductoSeed(19, "Harina de Maíz Maseca Nixtamal", "1 kg", "Bolsa", "Bolsa", "Abarrotes", "Harina para tortillas de maíz caseras", "7501030401283", 'N', 23.00, 15.00, 0.16, null));
        list.add(new ProductoSeed(20, "Café Soluble Nescafé Clásico", "200 g", "Frasco", "Frasco", "Abarrotes", "Café soluble aroma puro arábica", "7501030401290", 'N', 125.00, 88.00, 0.16, null));
        list.add(new ProductoSeed(20, "Café Soluble Nescafé Dolca", "170 g", "Frasco", "Frasco", "Abarrotes", "Café mezclado con caramelo suave", "7501030401306", 'N', 92.00, 64.00, 0.16, null));
        list.add(new ProductoSeed(20, "Café Molido Legal Tradicional", "400 g", "Bolsa", "Bolsa", "Abarrotes", "Café veracruzano tostado con caramelo", "7501030401313", 'N', 80.00, 54.00, 0.16, null));
        list.add(new ProductoSeed(20, "Chocolate Choco Milk Bolsa", "400 g", "Bolsa", "Bolsa", "Abarrotes", "Modificador lácteo fortificado en polvo", "7501030401320", 'N', 66.00, 45.00, 0.16, null));
        list.add(new ProductoSeed(20, "Chocolate Calimex en Polvo", "350 g", "Bolsa", "Bolsa", "Abarrotes", "Polvo para preparar leche con chocolate", "7501030401337", 'N', 42.00, 28.00, 0.16, null));
        list.add(new ProductoSeed(21, "Cereal Zucaritas Kellogg's", "600 g", "Caja", "Caja", "Abarrotes", "Hojuelas de maíz escarchadas", "7501030401344", 'N', 76.00, 52.00, 0.16, null));
        list.add(new ProductoSeed(21, "Cereal Corn Flakes Kellogg's", "500 g", "Caja", "Caja", "Abarrotes", "Hojuelas de maíz tostado natural", "7501030401351", 'N', 62.00, 42.00, 0.16, null));
        list.add(new ProductoSeed(21, "Cereal Choco Krispis Kellogg's", "550 g", "Caja", "Caja", "Abarrotes", "Arroz inflado chocolatoso con vitaminas", "7501030401368", 'N', 74.00, 50.00, 0.16, null));
        list.add(new ProductoSeed(21, "Cereal Froot Loops Kellogg's", "450 g", "Caja", "Caja", "Abarrotes", "Aros de maíz sabor frutal colores", "7501030401375", 'N', 75.00, 51.00, 0.16, null));
        list.add(new ProductoSeed(21, "Avena Integral Quaker", "475 g", "Bolsa", "Bolsa", "Abarrotes", "Avena entera rica en fibra soluble", "7501030401382", 'N', 33.00, 22.00, 0.16, null));
        list.add(new ProductoSeed(21, "Galletas Marías Gamesa", "170 g", "Empaque", "Bolsa", "Abarrotes", "Galleta dorada crujiente para café", "7501030401399", 'N', 19.00, 12.00, 0.16, null));
        list.add(new ProductoSeed(21, "Galletas Emperador Chocolate", "288 g", "Empaque", "Bolsa", "Abarrotes", "Galletas rellenas de crema de chocolate", "7501030401405", 'N', 27.00, 18.00, 0.16, null));
        list.add(new ProductoSeed(21, "Galletas Chokis Chispas", "228 g", "Empaque", "Bolsa", "Abarrotes", "Galleta con chispas de chocolate horneada", "7501030401412", 'N', 29.00, 19.00, 0.16, null));
        list.add(new ProductoSeed(20, "Miel de Abeja Pura Carlota", "370 g", "Frasco", "Frasco", "Abarrotes", "Miel natural de flores silvestres", "7501030401429", 'N', 70.00, 47.00, 0.16, null));
        list.add(new ProductoSeed(18, "Mermelada de Fresa McCormick", "450 g", "Frasco", "Frasco", "Abarrotes", "Mermelada con trozos de fresa entera", "7501030401436", 'N', 49.00, 33.00, 0.16, null));
        list.add(new ProductoSeed(20, "Cajeta Quemada Coronado", "370 g", "Botella", "Botella", "Abarrotes", "Dulce de leche de cabra espesa", "7501030401443", 'N', 55.00, 38.00, 0.16, null));
        list.add(new ProductoSeed(20, "Leche Condensada La Lechera", "375 g", "Lata", "Lata", "Abarrotes", "Leche entera dulce pasteurizada espesa", "7501030401450", 'N', 32.00, 22.00, 0.16, null));

        // PANADERÍA (15) - IVA 0% (5: Grupo Bimbo)
        list.add(new ProductoSeed(5, "Pan Blanco Bimbo Grande", "680 g", "Bolsa", "Empaque", "Panadería", "Pan de caja tradicional enriquecido", "7501000401019", 'N', 50.00, 37.00, 0.00, null));
        list.add(new ProductoSeed(5, "Pan Integral Bimbo Grande", "680 g", "Bolsa", "Empaque", "Panadería", "Pan de grano entero con salvado", "7501000401026", 'N', 55.00, 40.00, 0.00, null));
        list.add(new ProductoSeed(5, "Pan Tostado Clásico Bimbo", "210 g", "Caja", "Caja", "Panadería", "Rebanadas tostadas crujientes", "7501000401033", 'N', 37.00, 26.00, 0.00, null));
        list.add(new ProductoSeed(5, "Medias Noches Bimbo 8 pz", "8 pz", "Bolsa", "Empaque", "Panadería", "Pan suave para hot dogs", "7501000401040", 'N', 45.00, 32.00, 0.00, null));
        list.add(new ProductoSeed(5, "Bimbollos Bimbo con Ajonjolí", "8 pz", "Bolsa", "Empaque", "Panadería", "Pan para hamburguesas esponjoso", "7501000401057", 'N', 53.00, 38.00, 0.00, null));
        list.add(new ProductoSeed(5, "Donas Espolvoreadas Bimbo", "105 g", "Bolsa", "Empaque", "Panadería", "Donitas de trigo con azúcar glas", "7501000401064", 'N', 25.00, 17.00, 0.00, null));
        list.add(new ProductoSeed(5, "Mantecadas Vainilla Bimbo", "125 g", "Empaque", "Bolsa", "Panadería", "Panquecitos esponjosos dorados", "7501000401071", 'N', 27.00, 18.00, 0.00, null));
        list.add(new ProductoSeed(5, "Roles de Canela con Pasas", "365 g", "Empaque", "Caja", "Panadería", "Roles glaseados con canela", "7501000401088", 'N', 48.00, 33.00, 0.00, null));
        list.add(new ProductoSeed(5, "Nito Bimbo Chocolate", "62 g", "Empaque", "Bolsa", "Panadería", "Pastelito relleno de crema y chocolate", "7501000401095", 'N', 19.00, 12.50, 0.00, null));
        list.add(new ProductoSeed(5, "Panqué con Pasas Bimbo", "255 g", "Empaque", "Bolsa", "Panadería", "Panqué casero con pasas morenas", "7501000401101", 'N', 43.00, 30.00, 0.00, null));
        list.add(new ProductoSeed(5, "Tortillinas Tía Rosa 10 pz", "10 pz", "Bolsa", "Empaque", "Panadería", "Tortillas de harina de trigo delgadas", "7501000401118", 'N', 27.00, 18.00, 0.00, null));
        list.add(new ProductoSeed(5, "Cuernitos Hojaldrados Tía Rosa", "4 pz", "Bolsa", "Empaque", "Panadería", "Croissants esponjosos mantequilla", "7501000401125", 'N', 33.00, 23.00, 0.00, null));
        list.add(new ProductoSeed(5, "Doraditas Tía Rosa Miel", "110 g", "Bolsa", "Empaque", "Panadería", "Hojaldre crujiente acaramelado", "7501000401132", 'N', 24.00, 16.00, 0.00, null));
        list.add(new ProductoSeed(5, "Barritas de Fresa Marinela", "134 g", "Empaque", "Bolsa", "Panadería", "Galleta suave horneada rellena de fresa", "7501000401149", 'N', 22.00, 14.50, 0.00, null));
        list.add(new ProductoSeed(5, "Polvorones Naranja Marinela", "113 g", "Empaque", "Bolsa", "Panadería", "Galletas tradicionales sabor naranja", "7501000401156", 'N', 20.00, 13.00, 0.00, null));

        // LÁCTEOS Y SALCHICHONERÍA (25) - IVA 16% / 0% Huevo (22: Lala, 23: Alpura, 24: Danone, 25: Sigma Fud, 26: San Rafael, 27: Los Mangos)
        list.add(new ProductoSeed(22, "Leche Entera Lala Pasteurizada", "1 L", "Tetrapack", "Caja", "Lácteos y Salchichonería", "Leche pura con vitaminas A y D", "7501000501018", 'N', 29.50, 22.00, 0.16, null));
        list.add(new ProductoSeed(22, "Leche Deslactosada Lala", "1 L", "Tetrapack", "Caja", "Lácteos y Salchichonería", "Leche ligera de fácil digestión", "7501000501025", 'N', 31.50, 23.50, 0.16, null));
        list.add(new ProductoSeed(22, "Leche Semidescremada Lala", "1 L", "Tetrapack", "Caja", "Lácteos y Salchichonería", "Leche baja en grasas saturadas", "7501000501032", 'N', 30.50, 22.80, 0.16, null));
        list.add(new ProductoSeed(23, "Leche Entera Alpura Clásica", "1 L", "Tetrapack", "Caja", "Lácteos y Salchichonería", "Leche pura sabor crema", "7501000501049", 'N', 29.50, 22.00, 0.16, null));
        list.add(new ProductoSeed(25, "Mantequilla Gloria con Sal", "90 g", "Barra", "Empaque", "Lácteos y Salchichonería", "Mantequilla pura de vaca mexicana", "7501000501056", 'N', 26.00, 17.50, 0.16, null));
        list.add(new ProductoSeed(25, "Margarina Primavera con Sal", "225 g", "Tina", "Empaque", "Lácteos y Salchichonería", "Margarina vegetal suave para untar", "7501000501063", 'N', 29.00, 19.50, 0.16, null));
        list.add(new ProductoSeed(22, "Crema Ácida Entera Lala", "450 ml", "Vaso", "Frasco", "Lácteos y Salchichonería", "Crema pasteurizada de mesa espesa", "7501000501070", 'N', 39.00, 27.00, 0.16, null));
        list.add(new ProductoSeed(23, "Crema Reducida en Grasa Alpura", "450 ml", "Vaso", "Frasco", "Lácteos y Salchichonería", "Crema ligera para ensaladas", "7501000501087", 'N', 39.00, 27.00, 0.16, null));
        list.add(new ProductoSeed(22, "Yoghurt Lala Fresa Bebible", "220 g", "Botella", "Botella", "Lácteos y Salchichonería", "Yoghurt con frutas bebible", "7501000501094", 'N', 17.00, 11.00, 0.16, null));
        list.add(new ProductoSeed(24, "Yoghurt Danone Griego Natural", "120 g", "Vaso", "Empaque", "Lácteos y Salchichonería", "Yoghurt colado alto en proteína", "7501000501100", 'N', 22.00, 14.50, 0.16, null));
        list.add(new ProductoSeed(25, "Queso Panela Fud Fresco", "400 g", "Pieza", "Empaque", "Lácteos y Salchichonería", "Queso panela pasteurizado bajo en sal", "7501000501117", 'N', 72.00, 51.00, 0.16, null));
        list.add(new ProductoSeed(25, "Queso Oaxaca La Villita Hebra", "400 g", "Pieza", "Empaque", "Lácteos y Salchichonería", "Queso deshebrable para fundir", "7501000501124", 'N', 78.00, 55.00, 0.16, null));
        list.add(new ProductoSeed(26, "Queso Manchego NocheBuena", "400 g", "Pieza", "Empaque", "Lácteos y Salchichonería", "Queso madurado rebanado", "7501000501131", 'N', 92.00, 65.00, 0.16, null));
        list.add(new ProductoSeed(25, "Queso Crema Philadelphia Barra", "190 g", "Barra", "Empaque", "Lácteos y Salchichonería", "Queso crema para postres y dips", "7501000501148", 'N', 43.00, 30.00, 0.16, null));
        list.add(new ProductoSeed(25, "Queso Amarillo Americano Fud", "175 g", "Paquete", "Empaque", "Lácteos y Salchichonería", "Rebanadas individuales para sándwich", "7501000501155", 'N', 34.00, 23.00, 0.16, null));
        list.add(new ProductoSeed(25, "Jamón de Pavo Virginia Fud", "250 g", "Paquete", "Empaque", "Lácteos y Salchichonería", "Pechuga de pavo cocida baja en grasa", "7501000501162", 'N', 46.00, 33.00, 0.16, null));
        list.add(new ProductoSeed(26, "Jamón de Pierna San Rafael", "250 g", "Paquete", "Empaque", "Lácteos y Salchichonería", "Jamón fino de cerdo curado", "7501000501179", 'N', 66.00, 46.50, 0.16, null));
        list.add(new ProductoSeed(25, "Jamón Clásico Zwan Pavo", "250 g", "Paquete", "Empaque", "Lácteos y Salchichonería", "Jamón rebanado rendidor familiar", "7501000501186", 'N', 41.00, 28.00, 0.16, null));
        list.add(new ProductoSeed(26, "Salchicha de Pavo San Rafael", "500 g", "Paquete", "Empaque", "Lácteos y Salchichonería", "Salchichas de pavo finamente ahumadas", "7501000501193", 'N', 59.00, 42.00, 0.16, null));
        list.add(new ProductoSeed(25, "Salchicha Viena Fud Familiar", "500 g", "Paquete", "Empaque", "Lácteos y Salchichonería", "Salchicha tipo viena tradicional", "7501000501209", 'N', 48.00, 33.50, 0.16, null));
        list.add(new ProductoSeed(25, "Tocino Ahumado Fud Rebanado", "250 g", "Paquete", "Empaque", "Lácteos y Salchichonería", "Tiras de tocino crujiente de cerdo", "7501000501216", 'N', 61.00, 43.00, 0.16, null));
        list.add(new ProductoSeed(25, "Chorizo Ranchero de Cerdo", "200 g", "Pieza", "Empaque", "Lácteos y Salchichonería", "Chorizo condimentado con chile y ajo", "7501000501223", 'N', 34.00, 23.00, 0.16, null));
        list.add(new ProductoSeed(25, "Mortadela Fud con Pistaches", "250 g", "Paquete", "Empaque", "Lácteos y Salchichonería", "Fiambre fino sazonado", "7501000501230", 'N', 32.00, 21.00, 0.16, null));
        list.add(new ProductoSeed(27, "Huevo Blanco San Juan 12 pz", "12 pz", "Paquete", "Caja", "Lácteos y Salchichonería", "Huevo fresco seleccionado con cascarón limpio", "7501000501247", 'N', 42.00, 32.00, 0.00, null));
        list.add(new ProductoSeed(35, "Huevo Blanco Bachoco 30 pz", "30 pz", "Paquete", "Caja", "Lácteos y Salchichonería", "Cono de huevo fresco económico", "7501000501254", 'N', 89.00, 68.00, 0.00, null));

        // LIMPIEZA Y HOGAR (25) - IVA 16% (28: P&G, 29: Unilever, 30: Kimberly-Clark, 31: La Corona, 32: Colgate-Palmolive)
        list.add(new ProductoSeed(28, "Detergente Ariel Doble Poder", "1 kg", "Bolsa", "Bolsa", "Limpieza y Hogar", "Detergente en polvo multiusos", "7501000601015", 'N', 46.00, 32.00, 0.16, null));
        list.add(new ProductoSeed(28, "Detergente Ace Blancos", "1 kg", "Bolsa", "Bolsa", "Limpieza y Hogar", "Detergente para prendas blancas brillantes", "7501000601022", 'N', 43.00, 29.50, 0.16, null));
        list.add(new ProductoSeed(31, "Detergente Foca Ecológico", "1 kg", "Bolsa", "Bolsa", "Limpieza y Hogar", "Detergente en polvo biodegradable", "7501000601039", 'N', 40.00, 27.00, 0.16, null));
        list.add(new ProductoSeed(29, "Detergente Líquido Más Color", "1 L", "Botella", "Botella", "Limpieza y Hogar", "Protector de tonos y prendas oscuras", "7501000601046", 'N', 64.00, 44.50, 0.16, null));
        list.add(new ProductoSeed(28, "Suavizante Downy Floral", "750 ml", "Botella", "Botella", "Limpieza y Hogar", "Acondicionador de telas perfume duradero", "7501000601053", 'N', 39.00, 26.50, 0.16, null));
        list.add(new ProductoSeed(29, "Suavizante Suavitel Manantial", "850 ml", "Botella", "Botella", "Limpieza y Hogar", "Suavizante de ropa aroma fresco", "7501000601060", 'N', 37.00, 25.00, 0.16, null));
        list.add(new ProductoSeed(32, "Cloro Cloralex El Rendidor", "950 ml", "Botella", "Botella", "Limpieza y Hogar", "Desinfectante blanqueador antibacterial", "7501000601077", 'N', 20.00, 12.50, 0.16, null));
        list.add(new ProductoSeed(32, "Limpiador Fabuloso Lavanda", "1 L", "Botella", "Botella", "Limpieza y Hogar", "Limpiador multiusos aroma lavanda intensa", "7501000601084", 'N', 29.00, 19.00, 0.16, null));
        list.add(new ProductoSeed(32, "Limpiador Pinol Pino Original", "1 L", "Botella", "Botella", "Limpieza y Hogar", "Limpiador con aceite puro de pino", "7501000601091", 'N', 33.00, 22.50, 0.16, null));
        list.add(new ProductoSeed(32, "Lavatrastes Axion Limón Líquido", "750 ml", "Botella", "Botella", "Limpieza y Hogar", "Arrancagrasa potente para vajilla", "7501000601107", 'N', 43.00, 29.00, 0.16, null));
        list.add(new ProductoSeed(31, "Jabón de Barra Zote Rosa", "400 g", "Pieza", "Empaque", "Limpieza y Hogar", "Jabón puro tradicional para lavar a mano", "7501000601114", 'N', 25.00, 16.00, 0.16, null));
        list.add(new ProductoSeed(31, "Jabón de Barra Zote Blanco", "400 g", "Pieza", "Empaque", "Limpieza y Hogar", "Jabón suave para ropa delicada", "7501000601121", 'N', 25.00, 16.00, 0.16, null));
        list.add(new ProductoSeed(30, "Papel Higiénico Pétalo 4 rollos", "4 rollos", "Paquete", "Empaque", "Limpieza y Hogar", "Hojas dobles acolchadas resistentes", "7501000601138", 'N', 37.00, 24.50, 0.16, null));
        list.add(new ProductoSeed(30, "Papel Higiénico Regio Luxury", "4 rollos", "Paquete", "Empaque", "Limpieza y Hogar", "Papel ultra suave con extracto de seda", "7501000601145", 'N', 42.00, 28.00, 0.16, null));
        list.add(new ProductoSeed(30, "Servilletas Pétalo 100 piezas", "100 pz", "Paquete", "Bolsa", "Limpieza y Hogar", "Servilletas absorbentes de mesa", "7501000601152", 'N', 23.00, 14.50, 0.16, null));
        list.add(new ProductoSeed(30, "Toallas de Cocina Pétalo 2r", "2 rollos", "Paquete", "Empaque", "Limpieza y Hogar", "Toallas de papel para secar grasa", "7501000601169", 'N', 42.00, 28.00, 0.16, null));
        list.add(new ProductoSeed(32, "Fibra Esponja Scotch-Brite", "1 pz", "Pieza", "Empaque", "Limpieza y Hogar", "Fibra verde abrasiva con esponja", "7501000601176", 'N', 19.00, 12.00, 0.16, null));
        list.add(new ProductoSeed(32, "Bolsas para Basura Grande 90x120", "10 pz", "Paquete", "Empaque", "Limpieza y Hogar", "Bolsas de plástico calibre grueso", "7501000601183", 'N', 49.00, 32.00, 0.16, null));
        list.add(new ProductoSeed(32, "Insecticida Raid Casa y Jardín", "400 ml", "Lata", "Lata", "Limpieza y Hogar", "Mata moscas, mosquitos y hormigas", "7501000601190", 'N', 66.00, 45.00, 0.16, null));
        list.add(new ProductoSeed(32, "Pastilla Desodorante Glade", "1 pz", "Pieza", "Empaque", "Limpieza y Hogar", "Aromatizante para sanitario lavanda", "7501000601206", 'N', 16.00, 9.50, 0.16, null));
        list.add(new ProductoSeed(32, "Shampoo Caprice Manzana", "750 ml", "Botella", "Botella", "Limpieza y Hogar", "Cuidado capilar brillo y suavidad", "7501000601213", 'N', 38.00, 25.00, 0.16, null));
        list.add(new ProductoSeed(32, "Jabón de Tocador Palmolive Oliva", "150 g", "Pieza", "Empaque", "Limpieza y Hogar", "Jabón humectante con aceite natural", "7501000601220", 'N', 18.00, 11.50, 0.16, null));
        list.add(new ProductoSeed(32, "Pasta Dental Colgate Triple Acción", "100 ml", "Tubo", "Caja", "Limpieza y Hogar", "Protección contra caries y blanqueamiento", "7501000601237", 'N', 32.00, 20.00, 0.16, null));
        list.add(new ProductoSeed(32, "Cepillo Dental Colgate ZigZag", "1 pz", "Pieza", "Empaque", "Limpieza y Hogar", "Cerdas medias para limpieza interdental", "7501000601244", 'N', 24.00, 15.00, 0.16, null));
        list.add(new ProductoSeed(29, "Desodorante Rexona Clinical", "50 ml", "Frasco", "Empaque", "Limpieza y Hogar", "Antitranspirante barra protección extrema", "7501000601251", 'N', 78.00, 52.00, 0.16, null));

        // CARNES, FRUTAS, MASCOTAS Y FERRETERÍA (25)
        list.add(new ProductoSeed(33, "Manzana Roja Washington", "1 kg", "Kilo", "Bolsa", "Frutas y Verduras", "Manzana dulce fresca y crujiente", "7501000701014", 'N', 49.00, 33.00, 0.00, null));
        list.add(new ProductoSeed(33, "Plátano Tabasco Maduro", "1 kg", "Kilo", "Bolsa", "Frutas y Verduras", "Plátano dulce de primera calidad", "7501000701021", 'N', 25.00, 16.00, 0.00, null));
        list.add(new ProductoSeed(33, "Limón Colima con Semilla", "1 kg", "Kilo", "Bolsa", "Frutas y Verduras", "Limón verde con cáscara delgada", "7501000701038", 'N', 38.00, 24.00, 0.00, null));
        list.add(new ProductoSeed(33, "Aguacate Hass Michoacán", "1 kg", "Kilo", "Bolsa", "Frutas y Verduras", "Aguacate cremoso seleccionado", "7501000701045", 'N', 80.00, 54.00, 0.00, null));
        list.add(new ProductoSeed(33, "Jitomate Saladette Maduro", "1 kg", "Kilo", "Bolsa", "Frutas y Verduras", "Jitomate rojo fresco para salsas", "7501000701052", 'N', 34.00, 21.50, 0.00, null));
        list.add(new ProductoSeed(33, "Cebolla Blanca Limpia", "1 kg", "Kilo", "Bolsa", "Frutas y Verduras", "Cebolla blanca firme y crujiente", "7501000701069", 'N', 29.00, 18.50, 0.00, null));
        list.add(new ProductoSeed(33, "Papa Blanca Alpha", "1 kg", "Kilo", "Bolsa", "Frutas y Verduras", "Papa fresca para freír o cocer", "7501000701076", 'N', 36.00, 23.00, 0.00, null));
        list.add(new ProductoSeed(33, "Zanahoria Piel Lisa", "1 kg", "Kilo", "Bolsa", "Frutas y Verduras", "Zanahoria dulce naranja fresca", "7501000701083", 'N', 23.00, 14.50, 0.00, null));
        list.add(new ProductoSeed(35, "Pechuga de Pollo Fresca sin Hueso", "1 kg", "Kilo", "Empaque", "Carnes y Pescados", "Filete de pechuga de pollo magro", "7501000701090", 'N', 138.00, 98.00, 0.00, null));
        list.add(new ProductoSeed(34, "Milanesa de Cerdo Suave", "1 kg", "Kilo", "Empaque", "Carnes y Pescados", "Bistec de pulpa de cerdo fresca", "7501000701106", 'N', 118.00, 82.00, 0.00, null));
        list.add(new ProductoSeed(34, "Carne Molida de Res 90/10", "1 kg", "Kilo", "Empaque", "Carnes y Pescados", "Carne magra de res fresca molida", "7501000701113", 'N', 165.00, 118.00, 0.00, null));
        list.add(new ProductoSeed(34, "Bistec de Res para Asar", "1 kg", "Kilo", "Empaque", "Carnes y Pescados", "Corte tierno de res seleccionado", "7501000701120", 'N', 185.00, 135.00, 0.00, null));
        list.add(new ProductoSeed(36, "Filete de Tilapia Blanco Congelado", "1 kg", "Kilo", "Empaque", "Carnes y Pescados", "Filete sin espinas ni piel", "7501000701137", 'N', 128.00, 90.00, 0.00, null));
        list.add(new ProductoSeed(36, "Camarón Mediano sin Cabeza", "1 kg", "Kilo", "Empaque", "Carnes y Pescados", "Camarón fresco del golfo para coctel", "7501000701144", 'N', 220.00, 160.00, 0.00, null));
        list.add(new ProductoSeed(37, "Pedigree Perro Adulto Res", "2 kg", "Bolsa", "Bolsa", "Mascotas", "Alimento balanceado con proteínas", "7501000801013", 'N', 138.00, 98.00, 0.16, null));
        list.add(new ProductoSeed(37, "Dog Chow Adultos Pollo", "2 kg", "Bolsa", "Bolsa", "Mascotas", "Croquetas digestivas para canes", "7501000801020", 'N', 142.00, 101.00, 0.16, null));
        list.add(new ProductoSeed(38, "Whiskas Gatos Carne y Pescado", "1.5 kg", "Bolsa", "Bolsa", "Mascotas", "Alimento seco para felinos con taurina", "7501000801037", 'N', 124.00, 87.00, 0.16, null));
        list.add(new ProductoSeed(37, "Sobre Purina Felix Filetes", "85 g", "Sobre", "Empaque", "Mascotas", "Comida húmeda gourmet para gato", "7501000801044", 'N', 18.00, 12.00, 0.16, null));
        list.add(new ProductoSeed(40, "Foco LED Philips 9W Luz Fría", "1 pz", "Pieza", "Caja", "Ferretería", "Foco ahorrador luz blanca brillante", "7501000801051", 'N', 36.00, 23.00, 0.16, null));
        list.add(new ProductoSeed(39, "Cinta Aislar Negra Truper", "1 pz", "Pieza", "Empaque", "Ferretería", "Cinta vinílica aislante de electricidad", "7501000801068", 'N', 21.00, 13.00, 0.16, null));
        list.add(new ProductoSeed(41, "Pilas Alcalinas Duracell AA 4pz", "4 pz", "Paquete", "Empaque", "Ferretería", "Baterías de alta duración para juguetes", "7501000801075", 'N', 98.00, 67.00, 0.16, null));
        list.add(new ProductoSeed(41, "Pilas Alcalinas Duracell AAA 4pz", "4 pz", "Paquete", "Empaque", "Ferretería", "Baterías pequeñas para controles", "7501000801082", 'N', 98.00, 67.00, 0.16, null));
        list.add(new ProductoSeed(42, "Cuaderno Profesional Scribe 100h", "100 h", "Pieza", "Empaque", "Ferretería", "Cuaderno espiral pasta semidura", "7501000801099", 'N', 34.00, 21.00, 0.16, null));
        list.add(new ProductoSeed(42, "Bolígrafo Bic Cristal Negro", "1 pz", "Pieza", "Empaque", "Ferretería", "Pluma tinta punto mediano clásica", "7501000801105", 'N', 8.00, 4.50, 0.16, null));
        list.add(new ProductoSeed(39, "Extensión Eléctrica 3 Metros", "1 pz", "Pieza", "Empaque", "Ferretería", "Extensión doméstica de 3 contactos", "7501000801112", 'N', 65.00, 42.00, 0.16, null));

        return list;
    }
}
