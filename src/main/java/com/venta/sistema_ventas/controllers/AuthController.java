package com.venta.sistema_ventas.controllers;

import com.venta.sistema_ventas.models.Usuario;
import com.venta.sistema_ventas.models.Rol;
import com.venta.sistema_ventas.models.Vendedor;
import com.venta.sistema_ventas.repositories.UsuarioRepository;
import com.venta.sistema_ventas.repositories.VendedorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:3000")
public class AuthController {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private VendedorRepository vendedorRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JavaMailSender carteroMail;

    // REGISTRO - SOLO CLIENTE (sin opción a elegir rol)
    @PostMapping("/registrar")
    public ResponseEntity<String> registrarUsuario(@RequestBody Usuario usuario) {
        
        Optional<Usuario> usuarioExistente = usuarioRepository.findByEmail(usuario.getEmail());
        if (usuarioExistente.isPresent()) {
            return ResponseEntity.badRequest().body("El correo electrónico ya está registrado.");
        }

        String caracteres = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$";
        StringBuilder claveAleatoria = new StringBuilder();
        Random rnd = new Random();
        while (claveAleatoria.length() < 8) { 
            int index = (int) (rnd.nextFloat() * caracteres.length());
            claveAleatoria.append(caracteres.charAt(index));
        }
        String contraseñaLimpia = claveAleatoria.toString();

        usuario.setPassword(passwordEncoder.encode(contraseñaLimpia));
        
        // FORZAR ROL CLIENTE - No se permite registrar como VENDEDOR directamente
        usuario.setRol(Rol.CLIENTE);
        
        usuarioRepository.save(usuario);

        try {
            SimpleMailMessage correo = new SimpleMailMessage();
            correo.setTo(usuario.getEmail()); 
            correo.setSubject("¡Bienvenido a Valtrion! 🎉");
            correo.setText("Hola " + usuario.getNombreApellido() + ",\n\n" +
                    "Tu cuenta ha sido creada con éxito.\n" +
                    "Tus datos de acceso son los siguientes:\n\n" +
                    "📧 Correo: " + usuario.getEmail() + "\n" +
                    "🔑 Contraseña provisoria: " + contraseñaLimpia + "\n\n" +
                    "Ya puedes iniciar sesión en la plataforma.\n\n" +
                    "💡 ¿Querés vender en Valtrion? Podés solicitar convertirte en vendedor desde tu panel.\n" +
                    "Te recordamos que por cada venta se descuenta un 10% de comisión.");
            
            carteroMail.send(correo); 
            
            return ResponseEntity.ok("Se envió la contraseña al correo: " + usuario.getEmail());
            
        } catch (Exception e) {
            e.printStackTrace(); 
            return ResponseEntity.badRequest().body("Error crítico al enviar el correo: " + e.getMessage());
        }
    }

    // LOGIN - sin cambios
    @PostMapping("/login")
    public ResponseEntity<?> iniciarSesion(@RequestBody Usuario usuario) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findByEmail(usuario.getEmail());
        if (usuarioOpt.isEmpty()) {
            return ResponseEntity.badRequest().body("Error: El correo electrónico no existe.");
        }

        Usuario u = usuarioOpt.get();

        if (!passwordEncoder.matches(usuario.getPassword(), u.getPassword())) {
            return ResponseEntity.badRequest().body("Error: Contraseña incorrecta.");
        }

        // No devolver la contraseña por seguridad
        u.setPassword(null);
        return ResponseEntity.ok(u);
    }

    // NUEVO ENDPOINT: Solicitar ser vendedor (solo para clientes)
    @PostMapping("/solicitar-vendedor/{usuarioId}")
    public ResponseEntity<?> solicitarSerVendedor(
            @PathVariable Long usuarioId,
            @RequestBody Map<String, String> datos) {
        
        Optional<Usuario> usuarioOpt = usuarioRepository.findById(usuarioId);
        if (!usuarioOpt.isPresent()) {
            return ResponseEntity.badRequest().body("Usuario no encontrado");
        }
        
        Usuario usuario = usuarioOpt.get();
        
        // Verificar si ya es vendedor
        if (usuario.getRol() == Rol.VENDEDOR) {
            return ResponseEntity.badRequest().body("Ya eres vendedor");
        }
        
        // Verificar si ya tiene solicitud pendiente (opcional)
        Optional<Vendedor> vendedorExistente = vendedorRepository.findByUsuario(usuario);
        if (vendedorExistente.isPresent()) {
            return ResponseEntity.badRequest().body("Ya tienes un perfil de vendedor");
        }
        
        String cbuCvu = datos.get("cbuCvu");
        if (cbuCvu == null || cbuCvu.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("El CBU/CVU es obligatorio");
        }
        
        // Crear perfil de vendedor
        Vendedor vendedor = new Vendedor();
        vendedor.setUsuario(usuario);
        vendedor.setCbuCvu(cbuCvu);
        vendedor.setFechaSolicitud(LocalDateTime.now());
        vendedor.setAprobado(true);  // Auto-aprobado (puedes cambiarlo a false si requieres revisión manual)
        vendedor.setComisionPorcentaje(10.0);
        
        vendedorRepository.save(vendedor);
        
        // Actualizar rol del usuario a VENDEDOR
        usuario.setRol(Rol.VENDEDOR);
        usuarioRepository.save(usuario);
        
        // Enviar correo de confirmación
        try {
            SimpleMailMessage correo = new SimpleMailMessage();
            correo.setTo(usuario.getEmail());
            correo.setSubject("🎉 ¡Ahora eres vendedor en Valtrion!");
            correo.setText("Hola " + usuario.getNombreApellido() + ",\n\n" +
                    "¡Felicidades! Tu solicitud para ser vendedor ha sido aprobada.\n\n" +
                    "A partir de ahora puedes publicar productos y vender en nuestra plataforma.\n\n" +
                    "📌 Recuerda: Por cada venta que realices, se descontará automáticamente un 10% de comisión.\n" +
                    "✅ Publicar productos es completamente gratuito.\n\n" +
                    "💰 Tu CBU/CVU registrado: " + cbuCvu + "\n\n" +
                    "¡Que tengas muchas ventas!\n\n" +
                    "Equipo Valtrion");
            carteroMail.send(correo);
        } catch (Exception e) {
            // No falla la solicitud si el correo no se envía, solo se loguea
            e.printStackTrace();
        }
        
        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("mensaje", "¡Felicidades! Ahora eres vendedor. Recuerda que se te descontará el 10% por cada venta.");
        respuesta.put("comision", 10);
        respuesta.put("rol", "VENDEDOR");
        
        return ResponseEntity.ok(respuesta);
    }

    // Comprobante de venta - sin cambios importantes
    @PostMapping("/comprobante-venta")
    public ResponseEntity<String> enviarComprobantes(@RequestParam String emailCliente, 
                                                     @RequestParam String nombreCliente,
                                                     @RequestParam String detalles, 
                                                     @RequestParam Double total,
                                                     @RequestParam(required = false) String emailVendedor) {
        try {
            // A. Envío al Cliente
            SimpleMailMessage mailCliente = new SimpleMailMessage();
            mailCliente.setTo(emailCliente);
            mailCliente.setSubject("🧾 Tu comprobante de compra en Valtrion");
            mailCliente.setText("¡Hola " + nombreCliente + "!\n\n" +
                    "Gracias por tu compra. Aquí tienes el detalle de tu transacción:\n\n" +
                    "📦 Artículos: " + detalles + "\n" +
                    "💰 Total abonado: $" + total + "\n\n" +
                    "El vendedor ya está preparando tu pedido. ¡Que lo disfrutes!");
            carteroMail.send(mailCliente);

            // B. Envío al Vendedor
            if (emailVendedor != null && !emailVendedor.isEmpty() && !emailVendedor.equals("null")) {
                // Calcular comisión del 10%
                double comision = total * 0.10;
                double gananciaNeta = total - comision;
                
                SimpleMailMessage mailVendedor = new SimpleMailMessage();
                mailVendedor.setTo(emailVendedor);
                mailVendedor.setSubject("💰 ¡Realizaste una venta en Valtrion! 🚀");
                mailVendedor.setText("¡Buenas noticias!\n\n" +
                        "El usuario " + nombreCliente + " (" + emailCliente + ") te ha comprado el siguiente artículo:\n\n" +
                        "📋 Detalle: " + detalles + "\n" +
                        "💵 Monto total de la venta: $" + total + "\n" +
                        "📉 Comisión (10%): $" + String.format("%.2f", comision) + "\n" +
                        "💰 Monto a recibir (neto): $" + String.format("%.2f", gananciaNeta) + "\n\n" +
                        "Ponte en contacto con el comprador para coordinar la entrega.\n\n" +
                        "¡Gracias por vender con nosotros!");
                carteroMail.send(mailVendedor);
            }

            return ResponseEntity.ok("Comprobantes de correo enviados correctamente.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al despachar los comprobantes: " + e.getMessage());
        }
    }
}