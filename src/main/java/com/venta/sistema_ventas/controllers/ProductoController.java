package com.venta.sistema_ventas.controllers;

import com.venta.sistema_ventas.models.Producto;
import com.venta.sistema_ventas.models.Usuario;
import com.venta.sistema_ventas.models.Rol;
import com.venta.sistema_ventas.models.venta;
import com.venta.sistema_ventas.repositories.ProductoRepository;
import com.venta.sistema_ventas.repositories.UsuarioRepository;
import com.venta.sistema_ventas.repositories.VentaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

// IMPORTS DE APACHE POI CORREGIDOS Y COMPLETOS
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/productos")
@CrossOrigin(origins = "http://localhost:3000") 
public class ProductoController {

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private VentaRepository ventaRepository;

    private static final String UPLOAD_DIRECTORY = "uploads";

    private static final double COMISION_PORCENTAJE = 0.10; // 10% de comisión

    @GetMapping
    public List<Producto> obtenerTodosLosProductos() {
        List<Producto> productos = productoRepository.findAll();
        // Ocultar información sensible de los vendedores en la respuesta
        productos.forEach(p -> {
            if (p.getVendedor() != null) {
                p.getVendedor().setPassword(null);
            }
        });
        return productos;
    }

    @PostMapping("/agregar/{vendedorId}")
    public ResponseEntity<String> agregarProducto(
            @PathVariable Long vendedorId,
            @RequestParam("nombre") String nombre,
            @RequestParam("precio") Double precio,
            @RequestParam("stock") Integer stock,
            @RequestParam(value = "descripcion", required = false) String descripcion,
            @RequestParam("condicion") String condicion, 
            @RequestParam(value = "imagenFile", required = false) MultipartFile imagenFile 
    ) {
        
        Optional<Usuario> usuarioOpt = usuarioRepository.findById(vendedorId);
        if (usuarioOpt.isEmpty()) {
            return ResponseEntity.badRequest().body("Error: El usuario no existe.");
        }

        Usuario usuarioLogueado = usuarioOpt.get();

        if (usuarioLogueado.getRol() != Rol.VENDEDOR && usuarioLogueado.getRol() != Rol.DUEÑO) {
            return ResponseEntity.badRequest().body("Error: No tienes permisos.");
        }

        Producto producto = new Producto();
        producto.setNombre(nombre);
        producto.setPrecio(precio);
        producto.setStock(stock);
        producto.setDescripcion(descripcion);
        producto.setCondicion(condicion);
        producto.setVendedor(usuarioLogueado);

        if (imagenFile != null && !imagenFile.isEmpty()) {
            try {
                Path uploadPath = Paths.get(UPLOAD_DIRECTORY);
                if (!Files.exists(uploadPath)) {
                    Files.createDirectories(uploadPath);
                }

                String uniqueFilename = UUID.randomUUID().toString() + "_" + imagenFile.getOriginalFilename();
                Path filePath = uploadPath.resolve(uniqueFilename);

                Files.copy(imagenFile.getInputStream(), filePath);

                producto.setImagenUrl("/api/productos/images/" + uniqueFilename);

            } catch (IOException e) {
                return ResponseEntity.internalServerError().body("Error al guardar la imagen: " + e.getMessage());
            }
        } else {
            producto.setImagenUrl("https://via.placeholder.com/150"); 
        }

        productoRepository.save(producto);
        return ResponseEntity.ok("¡Éxito! El producto '" + producto.getNombre() + "' (" + condicion + ") fue publicado.");
    }

    // ENDPOINT: Comprar producto (con comisión del 10%)
    @PostMapping("/comprar/{productoId}")
    public ResponseEntity<?> comprarProducto(
            @PathVariable Long productoId,
            @RequestParam Long compradorId,
            @RequestParam Integer cantidad) {
        
        Optional<Producto> productoOpt = productoRepository.findById(productoId);
        if (productoOpt.isEmpty()) {
            return ResponseEntity.badRequest().body("Producto no encontrado");
        }
        
        Producto producto = productoOpt.get();
        
        if (producto.getStock() < cantidad) {
            return ResponseEntity.badRequest().body("Stock insuficiente. Stock disponible: " + producto.getStock());
        }
        
        Optional<Usuario> compradorOpt = usuarioRepository.findById(compradorId);
        if (compradorOpt.isEmpty()) {
            return ResponseEntity.badRequest().body("Comprador no encontrado");
        }
        
        Usuario comprador = compradorOpt.get();
        
        // Calcular montos con comisión
        double montoTotal = producto.getPrecio() * cantidad;
        double comision = montoTotal * COMISION_PORCENTAJE;
        double gananciaNetaVendedor = montoTotal - comision;
        
        // Actualizar stock del producto
        producto.setStock(producto.getStock() - cantidad);
        producto.setVendidosCount((producto.getVendidosCount() != null ? producto.getVendidosCount() : 0) + cantidad);
        productoRepository.save(producto);
        
        // Registrar la venta en la tabla de ventas (usando tu modelo venta)
        venta nuevaVenta = new venta();
        nuevaVenta.setProducto(producto);
        nuevaVenta.setComprador(comprador);
        nuevaVenta.setCantidadVendida(cantidad);
        nuevaVenta.setTotalGanado(gananciaNetaVendedor); // Guardamos la ganancia neta (después de comisión)
        nuevaVenta.setFechaVenta(LocalDateTime.now());
        
        ventaRepository.save(nuevaVenta);
        
        // Preparar respuesta
        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("mensaje", "Compra realizada exitosamente");
        respuesta.put("producto", producto.getNombre());
        respuesta.put("cantidad", cantidad);
        respuesta.put("montoTotal", montoTotal);
        respuesta.put("comision", comision);
        respuesta.put("comisionPorcentaje", COMISION_PORCENTAJE * 100);
        respuesta.put("gananciaNetaVendedor", gananciaNetaVendedor);
        respuesta.put("fechaVenta", LocalDateTime.now().toString());
        
        return ResponseEntity.ok(respuesta);
    }
    
    // ENDPOINT: Obtener ganancias de un vendedor (basado en sus productos vendidos)
    @GetMapping("/vendedor/{vendedorId}/ganancias")
    public ResponseEntity<?> obtenerGananciasVendedor(@PathVariable Long vendedorId) {
        
        // Buscar todas las ventas de productos de este vendedor
        List<venta> ventasDelVendedor = ventaRepository.findByProducto_Vendedor_Id(vendedorId);
        
        double totalVentas = 0;
        double totalGananciaNeta = 0;
        
        for (venta v : ventasDelVendedor) {
            double montoVenta = v.getProducto().getPrecio() * v.getCantidadVendida();
            totalVentas += montoVenta;
            totalGananciaNeta += v.getTotalGanado();
        }
        
        double totalComisiones = totalVentas - totalGananciaNeta;
        
        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("vendedorId", vendedorId);
        respuesta.put("totalVentas", totalVentas);
        respuesta.put("totalComisiones", totalComisiones);
        respuesta.put("totalGananciaNeta", totalGananciaNeta);
        respuesta.put("cantidadTransacciones", ventasDelVendedor.size());
        respuesta.put("comisionPorcentaje", COMISION_PORCENTAJE * 100);
        
        return ResponseEntity.ok(respuesta);
    }
    
    // ENDPOINT: Obtener historial de ventas de un producto específico
    @GetMapping("/{productoId}/ventas")
    public ResponseEntity<?> obtenerVentasDeProducto(@PathVariable Long productoId) {
        List<venta> ventas = ventaRepository.findByProducto_Id(productoId);
        
        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("productoId", productoId);
        respuesta.put("totalVendido", ventas.stream().mapToInt(venta::getCantidadVendida).sum());
        respuesta.put("cantidadTransacciones", ventas.size());
        respuesta.put("ventas", ventas);
        
        return ResponseEntity.ok(respuesta);
    }

    @GetMapping("/images/{filename:.+}")
    @ResponseBody
    public ResponseEntity<org.springframework.core.io.Resource> servirImagen(@PathVariable String filename) {
        try {
            Path file = Paths.get(UPLOAD_DIRECTORY).resolve(filename);
            org.springframework.core.io.Resource resource = new org.springframework.core.io.UrlResource(file.toUri());

            if (resource.exists() || resource.isReadable()) {
                return ResponseEntity.ok()
                        .header(org.springframework.http.HttpHeaders.CONTENT_TYPE, Files.probeContentType(file))
                        .body(resource);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> eliminarProducto(@PathVariable Long id) {
        try {
            if (!productoRepository.existsById(id)) {
                return ResponseEntity.badRequest().body("Error: El producto no existe.");
            }
            productoRepository.deleteById(id);
            return ResponseEntity.ok("Producto eliminado correctamente.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al eliminar.");
        }
    }

    @GetMapping("/vendedor/{vendedorId}/reporte-excel")
    public void descargarReporteExcel(@PathVariable Long vendedorId, HttpServletResponse response) throws IOException {
        
        List<Producto> todos = productoRepository.findAll();
        List<Producto> misProductos = todos.stream()
        .filter(p -> p.getVendedor() != null && p.getVendedor().getId().equals(vendedorId))
        .toList();

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=reporte_stock_valtrion.xlsx");

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Control de Stock");

        org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        
        CellStyle headerCellStyle = workbook.createCellStyle();
        headerCellStyle.setFont(headerFont);
        headerCellStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        headerCellStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        Row headerRow = sheet.createRow(0);
        String[] columnas = {"ID Producto", "Nombre", "Precio ($)", "Estado/Condición", "Unidades en Stock", "Unidades Vendidas", "Disponibilidad"};
        for (int i = 0; i < columnas.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(columnas[i]);
            cell.setCellStyle(headerCellStyle);
        }

        int rowNum = 1;
        for (Producto prod : misProductos) {
            Row row = sheet.createRow(rowNum++);

            row.createCell(0).setCellValue(prod.getId());
            row.createCell(1).setCellValue(prod.getNombre());
            row.createCell(2).setCellValue(prod.getPrecio());
            row.createCell(3).setCellValue(prod.getCondicion().toString());
            row.createCell(4).setCellValue(prod.getStock());
            
            int vendidosCount = (prod.getVendidosCount() != null) ? prod.getVendidosCount() : 0;
            row.createCell(5).setCellValue(vendidosCount);
            
            String disponibilidad = (prod.getStock() > 0) ? "CON STOCK" : "SIN STOCK (AGOTADO)";
            row.createCell(6).setCellValue(disponibilidad);
        }

        for (int i = 0; i < columnas.length; i++) {
            sheet.autoSizeColumn(i);
        }

        workbook.write(response.getOutputStream());
        workbook.close();
    }
}