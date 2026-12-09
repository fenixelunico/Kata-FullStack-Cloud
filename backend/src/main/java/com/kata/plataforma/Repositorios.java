package com.kata.plataforma;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
interface Usuarios extends JpaRepository<Modelo.Usuario,Long> { Optional<Modelo.Usuario> findByCorreo(String correo); }
interface Evaluaciones extends JpaRepository<Modelo.Evaluacion,Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from Evaluacion e where e.id = :id")
    Optional<Modelo.Evaluacion> bloquear(@org.springframework.data.repository.query.Param("id") Long id);
}
interface Preguntas extends JpaRepository<Modelo.Pregunta,Long> { List<Modelo.Pregunta> findByEvaluacionIdOrderById(Long id); long countByEvaluacionId(Long id); }
interface Casos extends JpaRepository<Modelo.CasoPrueba,Long> { List<Modelo.CasoPrueba> findByPreguntaIdOrderById(Long id); }
interface Intentos extends JpaRepository<Modelo.Intento,Long> { List<Modelo.Intento> findByEstudianteIdOrderByIdDesc(Long id); boolean existsByEvaluacionId(Long id); }
interface Respuestas extends JpaRepository<Modelo.Respuesta,Long> { List<Modelo.Respuesta> findByIntentoIdOrderById(Long id); Optional<Modelo.Respuesta> findByIntentoIdAndPreguntaId(Long intento,Long pregunta); }
