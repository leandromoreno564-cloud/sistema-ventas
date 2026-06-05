package com.venta.sistema_ventas.repositories;

import com.venta.sistema_ventas.models.Vendedor;
import com.venta.sistema_ventas.models.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface VendedorRepository extends JpaRepository<Vendedor, Long> {
    Optional<Vendedor> findByUsuario(Usuario usuario);
    Optional<Vendedor> findByUsuarioId(Long usuarioId);
}