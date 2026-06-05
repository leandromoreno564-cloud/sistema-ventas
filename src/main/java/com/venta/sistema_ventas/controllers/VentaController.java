package com.venta.sistema_ventas.controllers;

import com.venta.sistema_ventas.models.venta;
import com.venta.sistema_ventas.repositories.VentaRepository;
import com.venta.sistema_ventas.repositories.ProductoRepository;
import com.venta.sistema_ventas.models.Producto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/ventas")
@CrossOrigin(origins = "http://localhost:3000")
public class VentaController {

    @Autowired
    private VentaRepository ventaRepository;
    
    @Autowired
    private ProductoRepository productoRepository;

    @PostMapping("/registrar")
    public ResponseEntity<?> registrarVenta(@RequestBody Map<String, Object> ventaData) {
        try {
            venta nuevaVenta = new venta();
            
            // Extraer datos del JSON
            Integer cantidadVendida = (Integer) ventaData.get("cantidadVendida");
            Double totalGanado = (Double) ventaData.get("totalGanado");
            
            // Obtener producto
            Map<String, Object> productoData = (Map<String, Object>) ventaData.get("producto");
            Long productoId = ((Number) productoData.get("id")).longValue();
            Optional<Producto> productoOpt = productoRepository.findById(productoId);
            
            if (!productoOpt.isPresent()) {
                return ResponseEntity.badRequest().body("Producto no encontrado");
            }
            
            // Obtener comprador
            Map<String, Object> compradorData = (Map<String, Object>) ventaData.get("comprador");
            Long compradorId = ((Number) compradorData.get("id")).longValue();
            
            nuevaVenta.setCantidadVendida(cantidadVendida);
            nuevaVenta.setTotalGanado(totalGanado);
            nuevaVenta.setFechaVenta(LocalDateTime.now());
            nuevaVenta.setProducto(productoOpt.get());
            
            // Si tienes la relación con Usuario/Comprador
            // nuevaVenta.setComprador(usuarioRepository.findById(compradorId).orElse(null));
            
            venta savedVenta = ventaRepository.save(nuevaVenta);
            return ResponseEntity.ok(savedVenta);
            
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body("Error al registrar venta: " + e.getMessage());
        }
    }

    @GetMapping("/vendedor/{vendedorId}")
    public ResponseEntity<List<venta>> getVentasByVendedor(@PathVariable Long vendedorId) {
        List<venta> ventas = ventaRepository.findByProducto_Vendedor_Id(vendedorId);
        return ResponseEntity.ok(ventas);
    }

    @GetMapping("/producto/{productoId}")
    public ResponseEntity<List<venta>> getVentasByProducto(@PathVariable Long productoId) {
        List<venta> ventas = ventaRepository.findByProducto_Id(productoId);
        return ResponseEntity.ok(ventas);
    }

    @GetMapping("/comprador/{compradorId}")
    public ResponseEntity<List<venta>> getVentasByComprador(@PathVariable Long compradorId) {
        List<venta> ventas = ventaRepository.findByComprador_Id(compradorId);
        return ResponseEntity.ok(ventas);
    }

    @GetMapping("/todas")
    public ResponseEntity<List<venta>> getAllVentas() {
        List<venta> ventas = ventaRepository.findAll();
        return ResponseEntity.ok(ventas);
    }
}