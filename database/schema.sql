CREATE DATABASE  IF NOT EXISTS `super` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;
USE `super`;
-- MySQL dump 10.13  Distrib 8.0.41, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: super
-- ------------------------------------------------------
-- Server version	8.4.4

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `bitacoraauditoria`
--

DROP TABLE IF EXISTS `bitacoraauditoria`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bitacoraauditoria` (
  `IdAuditoria` bigint NOT NULL AUTO_INCREMENT,
  `Accion` varchar(80) NOT NULL,
  `Detalles` varchar(2000) DEFAULT NULL,
  `DireccionIp` varchar(60) DEFAULT NULL,
  `FechaHora` datetime(6) NOT NULL,
  `IdEmpleado` int NOT NULL,
  `Modulo` varchar(50) NOT NULL,
  `NombreEmpleado` varchar(150) DEFAULT NULL,
  `Rol` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`IdAuditoria`)
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `cliente`
--

DROP TABLE IF EXISTS `cliente`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cliente` (
  `IdCliente` varchar(36) NOT NULL,
  `Nombre` varchar(255) DEFAULT NULL,
  `ApellidoPaterno` varchar(255) DEFAULT NULL,
  `ApellidoMaterno` varchar(255) DEFAULT NULL,
  `NumeroTelefono` varchar(255) DEFAULT NULL,
  `Correo` varchar(255) NOT NULL,
  `UIDTarjeta` varchar(255) DEFAULT NULL,
  `Puntos` decimal(38,2) DEFAULT NULL,
  `Eliminado` tinyint(1) DEFAULT '0',
  PRIMARY KEY (`IdCliente`),
  UNIQUE KEY `Correo` (`Correo`),
  UNIQUE KEY `NumeroTelefono` (`NumeroTelefono`),
  KEY `idx_clienteNombre` (`Nombre`),
  KEY `idx_clienteCorreo` (`Correo`),
  KEY `idx_clienteUIDTarjeta` (`UIDTarjeta`),
  KEY `idx_clienteNumeroTelefono` (`NumeroTelefono`)
) /*!50100 TABLESPACE `ts_personas` STORAGE DISK */ ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `compra`
--

DROP TABLE IF EXISTS `compra`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `compra` (
  `IdCompra` int unsigned NOT NULL AUTO_INCREMENT,
  `IdProveedor` varchar(36) NOT NULL,
  `FechaImpresion` date NOT NULL,
  `HoraImpresion` time NOT NULL,
  `TotalCompra` decimal(38,2) DEFAULT NULL,
  `Notas` varchar(500) DEFAULT NULL,
  PRIMARY KEY (`IdCompra`),
  KEY `idx_compraIdProveedor` (`IdProveedor`),
  KEY `idx_compraImpresion` (`FechaImpresion`)
) /*!50100 TABLESPACE `ts_compras` STORAGE DISK */ ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `configuracionsucursal`
--

DROP TABLE IF EXISTS `configuracionsucursal`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `configuracionsucursal` (
  `IdSucursal` int NOT NULL AUTO_INCREMENT,
  `NombreComercial` varchar(150) NOT NULL,
  `RazonSocial` varchar(150) NOT NULL,
  `Rfc` varchar(20) NOT NULL,
  `Direccion` varchar(255) NOT NULL,
  `Telefono` varchar(20) NOT NULL,
  `CorreoContacto` varchar(120) NOT NULL,
  `LemaTicket` varchar(255) DEFAULT 'Los guardianes de tu dinero',
  `PieTicket` varchar(255) DEFAULT 'GRACIAS POR SU COMPRA, VUELVA PRONTO',
  `LogotipoUrl` varchar(255) DEFAULT '/logo.png',
  `ImpresoraPredeterminada` varchar(100) DEFAULT 'POS-58',
  PRIMARY KEY (`IdSucursal`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `detallecompra`
--

DROP TABLE IF EXISTS `detallecompra`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detallecompra` (
  `IdDetalleCompra` int unsigned NOT NULL AUTO_INCREMENT,
  `IdProducto` smallint unsigned NOT NULL,
  `IdCompra` int unsigned NOT NULL,
  `Cantidad` int NOT NULL,
  `Precio` decimal(38,2) NOT NULL,
  PRIMARY KEY (`IdDetalleCompra`),
  KEY `idx_detalleCompraIdProducto` (`IdProducto`),
  KEY `idx_detalleCompraIdCompra` (`IdCompra`),
  CONSTRAINT `detallecompra_ibfk_1` FOREIGN KEY (`IdProducto`) REFERENCES `producto` (`IdProducto`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `detallecompra_ibfk_2` FOREIGN KEY (`IdCompra`) REFERENCES `compra` (`IdCompra`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `detallecompra_chk_1` CHECK ((`Cantidad` > 0)),
  CONSTRAINT `detallecompra_chk_2` CHECK ((`Precio` > 0))
) /*!50100 TABLESPACE `ts_compras` STORAGE DISK */ ENGINE=InnoDB AUTO_INCREMENT=55 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `detalleventa`
--

DROP TABLE IF EXISTS `detalleventa`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalleventa` (
  `IdDetalleVenta` int unsigned NOT NULL AUTO_INCREMENT,
  `IdProducto` smallint unsigned NOT NULL,
  `IdTicket` int unsigned NOT NULL,
  `Cantidad` int NOT NULL,
  `Precio` decimal(38,2) NOT NULL,
  `DescuentoAplicado` decimal(38,2) DEFAULT NULL,
  `CostoCompra` decimal(38,2) DEFAULT NULL,
  `TasaIva` decimal(38,2) DEFAULT NULL,
  PRIMARY KEY (`IdDetalleVenta`),
  KEY `idx_detalleVentaIdProducto` (`IdProducto`),
  KEY `idx_detalleVentaIdTicket` (`IdTicket`),
  CONSTRAINT `detalleventa_ibfk_1` FOREIGN KEY (`IdProducto`) REFERENCES `producto` (`IdProducto`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `detalleventa_ibfk_2` FOREIGN KEY (`IdTicket`) REFERENCES `ticket` (`IdTicket`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `detalleventa_chk_1` CHECK ((`Cantidad` > 0)),
  CONSTRAINT `detalleventa_chk_2` CHECK ((`Precio` > 0))
) /*!50100 TABLESPACE `ts_ventas` STORAGE DISK */ ENGINE=InnoDB AUTO_INCREMENT=245 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `empleado`
--

DROP TABLE IF EXISTS `empleado`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `empleado` (
  `IdEmpleado` int NOT NULL,
  `Nombre` varchar(255) DEFAULT NULL,
  `ApellidoPaterno` varchar(255) DEFAULT NULL,
  `ApellidoMaterno` varchar(255) DEFAULT NULL,
  `Permisos` char(1) NOT NULL,
  `Tipo` varchar(255) DEFAULT NULL,
  `Correo` varchar(255) NOT NULL,
  `Contrasena` varchar(255) DEFAULT NULL,
  `UIDTarjeta` varchar(255) DEFAULT NULL,
  `Activo` varchar(255) DEFAULT NULL,
  `UltimaConexion` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `SessionToken` varchar(255) DEFAULT NULL,
  `Eliminado` tinyint(1) DEFAULT '0',
  PRIMARY KEY (`IdEmpleado`),
  UNIQUE KEY `Correo` (`Correo`),
  KEY `idx_empleadoNombre` (`Nombre`),
  KEY `idx_empleadoCorreo` (`Correo`),
  KEY `idx_empleadoUIDTarjeta` (`UIDTarjeta`)
) /*!50100 TABLESPACE `ts_personas` STORAGE DISK */ ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `generarticket`
--

DROP TABLE IF EXISTS `generarticket`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `generarticket` (
  `IdTicket` int unsigned NOT NULL,
  `IdEmpleado` int NOT NULL,
  KEY `IdTicket` (`IdTicket`),
  KEY `IdEmpleado` (`IdEmpleado`),
  CONSTRAINT `generarticket_ibfk_1` FOREIGN KEY (`IdTicket`) REFERENCES `ticket` (`IdTicket`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `generarticket_ibfk_2` FOREIGN KEY (`IdEmpleado`) REFERENCES `empleado` (`IdEmpleado`) ON DELETE CASCADE ON UPDATE CASCADE
) /*!50100 TABLESPACE `ts_relaciones` STORAGE DISK */ ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `lote`
--

DROP TABLE IF EXISTS `lote`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lote` (
  `IdLote` int NOT NULL AUTO_INCREMENT,
  `IdProducto` smallint unsigned NOT NULL,
  `CantidadActual` int NOT NULL,
  `FechaCaducidad` date NOT NULL,
  `FechaIngreso` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`IdLote`),
  KEY `IdProducto` (`IdProducto`),
  CONSTRAINT `lote_ibfk_1` FOREIGN KEY (`IdProducto`) REFERENCES `producto` (`IdProducto`)
) ENGINE=InnoDB AUTO_INCREMENT=68 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `obtiene`
--

DROP TABLE IF EXISTS `obtiene`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `obtiene` (
  `IdCompra` int unsigned NOT NULL,
  `IdEmpleado` int NOT NULL,
  KEY `IdCompra` (`IdCompra`),
  KEY `IdEmpleado` (`IdEmpleado`),
  CONSTRAINT `obtiene_ibfk_1` FOREIGN KEY (`IdCompra`) REFERENCES `compra` (`IdCompra`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `obtiene_ibfk_2` FOREIGN KEY (`IdEmpleado`) REFERENCES `empleado` (`IdEmpleado`) ON DELETE CASCADE ON UPDATE CASCADE
) /*!50100 TABLESPACE `ts_relaciones` STORAGE DISK */ ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `operacioncaja`
--

DROP TABLE IF EXISTS `operacioncaja`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `operacioncaja` (
  `IdOperacionCaja` smallint unsigned NOT NULL AUTO_INCREMENT,
  `NombreOperacion` varchar(255) NOT NULL,
  `Fecha` date NOT NULL,
  `Hora` time NOT NULL,
  `Cantidad` decimal(38,2) NOT NULL,
  PRIMARY KEY (`IdOperacionCaja`),
  KEY `idx_operacionCajaNombreOperacion` (`NombreOperacion`),
  KEY `idx_operacionCajaFecha` (`Fecha`),
  KEY `idx_opcaja_emp_fecha_op` (`Fecha`,`NombreOperacion`)
) /*!50100 TABLESPACE `ts_caja` STORAGE DISK */ ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `producto`
--

DROP TABLE IF EXISTS `producto`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `producto` (
  `IdProducto` smallint unsigned NOT NULL AUTO_INCREMENT,
  `nombre` varchar(100) NOT NULL,
  `concentracionProducto` varchar(255) DEFAULT NULL,
  `tipoPresentacion` varchar(255) DEFAULT NULL,
  `tipoEnvase` varchar(255) DEFAULT NULL,
  `unidadesPorEnvase` double DEFAULT NULL,
  `categoria` varchar(255) DEFAULT NULL,
  `descripcion` varchar(255) DEFAULT NULL,
  `codigoBarras` varchar(50) DEFAULT NULL,
  `Receta` char(1) NOT NULL,
  `precioEmpleado` decimal(38,2) DEFAULT NULL,
  `precioInvitado` decimal(38,2) DEFAULT NULL,
  `Eliminado` tinyint(1) DEFAULT '0',
  `CostoUltimaCompra` decimal(38,2) DEFAULT NULL,
  `MargenGanancia` decimal(38,2) DEFAULT NULL,
  `TasaIva` decimal(38,2) DEFAULT NULL,
  `SubcategoriaMedica` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`IdProducto`),
  UNIQUE KEY `CodigoBarras` (`codigoBarras`),
  KEY `idx_productoNombre` (`nombre`),
  KEY `idx_productoCategoria` (`categoria`),
  KEY `idx_productoCodigoBarras` (`codigoBarras`),
  CONSTRAINT `producto_chk_1` CHECK ((`unidadesPorEnvase` > 0)),
  CONSTRAINT `producto_chk_2` CHECK ((`precioEmpleado` > 0)),
  CONSTRAINT `producto_chk_3` CHECK ((`precioInvitado` > 0))
) /*!50100 TABLESPACE `ts_productos` STORAGE DISK */ ENGINE=InnoDB AUTO_INCREMENT=88 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `proveedor`
--

DROP TABLE IF EXISTS `proveedor`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `proveedor` (
  `IdProveedor` varchar(36) NOT NULL,
  `Nombre` varchar(255) DEFAULT NULL,
  `ApellidoPaterno` varchar(255) DEFAULT NULL,
  `ApellidoMaterno` varchar(255) DEFAULT NULL,
  `NumeroTelefono` varchar(255) DEFAULT NULL,
  `Correo` varchar(255) NOT NULL,
  `Eliminado` tinyint(1) DEFAULT '0',
  PRIMARY KEY (`IdProveedor`),
  UNIQUE KEY `Correo` (`Correo`),
  UNIQUE KEY `NumeroTelefono` (`NumeroTelefono`),
  KEY `idx_proveedorNombre` (`Nombre`),
  KEY `idx_proveedorCorreo` (`Correo`),
  KEY `idx_proveedorNumeroTelefono` (`NumeroTelefono`)
) /*!50100 TABLESPACE `ts_personas` STORAGE DISK */ ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `realiza`
--

DROP TABLE IF EXISTS `realiza`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `realiza` (
  `IdEmpleado` int NOT NULL,
  `IdOperacionCaja` smallint unsigned NOT NULL,
  KEY `IdOperacionCaja` (`IdOperacionCaja`),
  KEY `IdEmpleado` (`IdEmpleado`),
  CONSTRAINT `realiza_ibfk_1` FOREIGN KEY (`IdOperacionCaja`) REFERENCES `operacioncaja` (`IdOperacionCaja`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `realiza_ibfk_2` FOREIGN KEY (`IdEmpleado`) REFERENCES `empleado` (`IdEmpleado`) ON DELETE CASCADE ON UPDATE CASCADE
) /*!50100 TABLESPACE `ts_relaciones` STORAGE DISK */ ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `redespermitidas`
--

DROP TABLE IF EXISTS `redespermitidas`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `redespermitidas` (
  `IdRed` int NOT NULL AUTO_INCREMENT,
  `NombreIdentificador` varchar(120) NOT NULL,
  `DireccionIp` varchar(60) NOT NULL,
  `Activo` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`IdRed`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `ticket`
--

DROP TABLE IF EXISTS `ticket`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ticket` (
  `IdTicket` int unsigned NOT NULL AUTO_INCREMENT,
  `IdCliente` varchar(36) NOT NULL,
  `FechaImpresion` date NOT NULL,
  `HoraImpresion` time NOT NULL,
  `tipoPago` varchar(255) NOT NULL,
  `montoEntregado` decimal(38,2) DEFAULT NULL,
  `descuentoTotal` decimal(38,2) DEFAULT NULL,
  `idEmpleado` bigint DEFAULT NULL,
  `totalVenta` decimal(38,2) DEFAULT NULL,
  `pagoEfectivo` decimal(38,2) DEFAULT '0.00',
  `pagoDebito` decimal(38,2) DEFAULT '0.00',
  `pagoPuntos` decimal(38,2) DEFAULT '0.00',
  PRIMARY KEY (`IdTicket`),
  KEY `idx_ticketIdCliente` (`IdCliente`),
  KEY `idx_ticketFechaImpresion` (`FechaImpresion`),
  KEY `idx_ticket_emp_fecha` (`idEmpleado`,`FechaImpresion`),
  CONSTRAINT `ticket_ibfk_1` FOREIGN KEY (`IdCliente`) REFERENCES `cliente` (`IdCliente`) ON DELETE CASCADE ON UPDATE CASCADE
) /*!50100 TABLESPACE `ts_ventas` STORAGE DISK */ ENGINE=InnoDB AUTO_INCREMENT=81 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping events for database 'super'
--

--
-- Dumping routines for database 'super'
--
/*!50003 DROP PROCEDURE IF EXISTS `buscarProductoPorCodigo` */;
/*!50003 SET @saved_cs_client      = @@character_set_client */ ;
/*!50003 SET @saved_cs_results     = @@character_set_results */ ;
/*!50003 SET @saved_col_connection = @@collation_connection */ ;
/*!50003 SET character_set_client  = utf8mb4 */ ;
/*!50003 SET character_set_results = utf8mb4 */ ;
/*!50003 SET collation_connection  = utf8mb4_0900_ai_ci */ ;
/*!50003 SET @saved_sql_mode       = @@sql_mode */ ;
/*!50003 SET sql_mode              = 'ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION' */ ;
DELIMITER ;;
CREATE PROCEDURE `buscarProductoPorCodigo`(IN codigo VARCHAR(20))
BEGIN
    SELECT
        Nombre,
        TRIM(SUBSTRING_INDEX(ConcentracionProducto, ' ', 1)) AS CantidadConcentracion,
		TRIM(SUBSTRING_INDEX(ConcentracionProducto, ' ', -1)) AS Concentracion,
        TipoPresentacion,
        TipoEnvase,
        UnidadesPorEnvase,
        Categoria,
        Descripcion,
        Receta
    FROM producto
    WHERE CodigoBarras = codigo
    LIMIT 1;
END ;;
DELIMITER ;
/*!50003 SET sql_mode              = @saved_sql_mode */ ;
/*!50003 SET character_set_client  = @saved_cs_client */ ;
/*!50003 SET character_set_results = @saved_cs_results */ ;
/*!50003 SET collation_connection  = @saved_col_connection */ ;
/*!50003 DROP PROCEDURE IF EXISTS `ObtenerProductosPorTicket` */;
/*!50003 SET @saved_cs_client      = @@character_set_client */ ;
/*!50003 SET @saved_cs_results     = @@character_set_results */ ;
/*!50003 SET @saved_col_connection = @@collation_connection */ ;
/*!50003 SET character_set_client  = utf8mb4 */ ;
/*!50003 SET character_set_results = utf8mb4 */ ;
/*!50003 SET collation_connection  = utf8mb4_0900_ai_ci */ ;
/*!50003 SET @saved_sql_mode       = @@sql_mode */ ;
/*!50003 SET sql_mode              = 'ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION' */ ;
DELIMITER ;;
CREATE PROCEDURE `ObtenerProductosPorTicket`(IN p_IdTicket SMALLINT UNSIGNED)
BEGIN
    SELECT 
        P.Nombre AS Producto, 
        DV.Cantidad, 
        DV.Precio
    FROM DetalleVenta DV
    JOIN Producto P ON DV.IdProducto = P.IdProducto
    WHERE DV.IdTicket = p_IdTicket;
END ;;
DELIMITER ;
/*!50003 SET sql_mode              = @saved_sql_mode */ ;
/*!50003 SET character_set_client  = @saved_cs_client */ ;
/*!50003 SET character_set_results = @saved_cs_results */ ;
/*!50003 SET collation_connection  = @saved_col_connection */ ;
/*!50003 DROP PROCEDURE IF EXISTS `ObtenerSaldoNetoDiario` */;
/*!50003 SET @saved_cs_client      = @@character_set_client */ ;
/*!50003 SET @saved_cs_results     = @@character_set_results */ ;
/*!50003 SET @saved_col_connection = @@collation_connection */ ;
/*!50003 SET character_set_client  = utf8mb4 */ ;
/*!50003 SET character_set_results = utf8mb4 */ ;
/*!50003 SET collation_connection  = utf8mb4_0900_ai_ci */ ;
/*!50003 SET @saved_sql_mode       = @@sql_mode */ ;
/*!50003 SET sql_mode              = 'ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION' */ ;
DELIMITER ;;
CREATE PROCEDURE `ObtenerSaldoNetoDiario`(
    IN p_IdEmpleado SMALLINT UNSIGNED,
    OUT p_SaldoNeto DECIMAL(20,2)
)
BEGIN
    DECLARE v_TotalVentas DECIMAL(20,2) DEFAULT 0;
    DECLARE v_TotalRetiros DECIMAL(20,2) DEFAULT 0;

    -- 1) Sumar ventas del día por empleado
    SELECT IFNULL(SUM(dv.Cantidad * dv.Precio), 0)
    INTO v_TotalVentas
    FROM DetalleVenta dv
    JOIN Ticket t
      ON dv.IdTicket = t.IdTicket
    JOIN GenerarTicket gt
      ON t.IdTicket = gt.IdTicket
    WHERE t.FechaImpresion = CURDATE()          -- fecha actual :contentReference[oaicite:0]{index=0}
      AND gt.IdEmpleado = p_IdEmpleado;

    -- 2) Sumar retiros del día por empleado
    SELECT IFNULL(SUM(oc.Cantidad), 0)
    INTO v_TotalRetiros
    FROM OperacionCaja oc
    JOIN Realiza r
      ON oc.IdOperacionCaja = r.IdOperacionCaja
    WHERE oc.Fecha = CURDATE()                   -- fecha actual :contentReference[oaicite:1]{index=1}
      AND r.IdEmpleado = p_IdEmpleado;

    -- 3) Calcular saldo neto
    SET p_SaldoNeto = v_TotalVentas - v_TotalRetiros;
END ;;
DELIMITER ;
/*!50003 SET sql_mode              = @saved_sql_mode */ ;
/*!50003 SET character_set_client  = @saved_cs_client */ ;
/*!50003 SET character_set_results = @saved_cs_results */ ;
/*!50003 SET collation_connection  = @saved_col_connection */ ;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-09-19 12:14:30
