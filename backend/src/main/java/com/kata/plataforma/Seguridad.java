package com.kata.plataforma;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class Seguridad {
    @org.springframework.beans.factory.annotation.Value("${kata.cors.origins:http://localhost:5173,http://127.0.0.1:5173}")
    private String origenes;

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(Usuarios usuarios) {

        return correo -> {

            var usuario = usuarios.findByCorreo(correo)
                    .orElseThrow(() ->
                            new UsernameNotFoundException("Usuario no encontrado")
                    );

            return User.withUsername(usuario.correo)
                    .password(usuario.claveCifrada)
                    .roles(usuario.rol.name())
                    .build();
        };
    }

    @Bean
    SecurityFilterChain filtro(HttpSecurity http) throws Exception {

        return http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        .requestMatchers("/api/administracion/**")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers("/api/gestion/**")
                        .hasAnyRole("ADMINISTRADOR", "DOCENTE")
                        .requestMatchers("/api/estudiante/**")
                        .hasRole("ESTUDIANTE")
                        .requestMatchers("/api/**").authenticated()

                        .anyRequest().permitAll()
                )

                .httpBasic(basic -> basic.authenticationEntryPoint((req,res,ex)->{
                    res.setStatus(401);res.setContentType("application/json;charset=UTF-8");res.getWriter().write("{\"message\":\"Credenciales inválidas o sesión no autenticada\"}");
                }))
                .exceptionHandling(errors -> errors.accessDeniedHandler((req,res,ex)->{
                    res.setStatus(403);res.setContentType("application/json;charset=UTF-8");res.getWriter().write("{\"message\":\"No tienes permiso para esta operación\"}");
                }))

                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuracion = new CorsConfiguration();
        configuracion.setAllowedOrigins(List.of(origenes.split(",")));
        configuracion.setAllowedMethods(List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
        ));
        configuracion.setAllowedHeaders(List.of(
                "Authorization",
                "Content-Type",
                "Accept"
        ));

        configuracion.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource origen =
                new UrlBasedCorsConfigurationSource();

        origen.registerCorsConfiguration("/**", configuracion);

        return origen;
    }
}