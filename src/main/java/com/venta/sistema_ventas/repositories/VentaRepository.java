package com.venta.sistema_ventas.repositories;

import com.venta.sistema_ventas.models.venta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface VentaRepository extends JpaRepository<venta, Long> {
    // Buscar ventas por ID del vendedor (a través del producto)
    List<venta> findByProducto_Vendedor_Id(Long vendedorId);
    
    // Buscar ventas por ID del producto
    List<venta> findByProducto_Id(Long productoId);
    
    // Buscar ventas por comprador
    List<venta> findByComprador_Id(Long compradorId);
}