package com.venta.sistema_ventas.security; // Asegurate de que este paquete coincida con tu estructura

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // 1. Configuramos el encriptador de contraseñas (que ya estabas usando)
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // 2. Educamos al "Patovica" (Spring Security)
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(Customizer.withDefaults()) // Habilita la configuración CORS que armamos abajo
            .csrf(csrf -> csrf.disable())    // Desactiva CSRF (necesario para poder enviar datos POST desde React)
            .authorizeHttpRequests(auth -> auth
                .anyRequest().permitAll()    // Por ahora, dejamos las puertas abiertas para que React trabaje tranquilo
            );

        return http.build();
    }

    // 3. Le decimos exactamente a quién dejar pasar (A React en el puerto 3000)
    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList("http://localhost:3000")); // Dejamos pasar a tu React
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS")); // Le permitimos enviar y pedir datos
        configuration.setAllowedHeaders(Arrays.asList("*")); // Permitimos cualquier tipo de paquete de datos
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration); // Aplicamos esta regla a todas las rutas (/api/auth, /api/productos, etc)
        return source;
    }
}