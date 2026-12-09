package com.kata.plataforma;
import jakarta.persistence.*;
import java.time.Instant;

class Modelo {
    @Entity @Table(name="usuarios")
    static class Usuario {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
        @Column(nullable=false) public String nombre;
        @Column(nullable=false,unique=true) public String correo;
        @Column(name="clave_cifrada",nullable=false) public String claveCifrada;
        @Enumerated(EnumType.STRING) @Column(nullable=false) public Rol rol;
        protected Usuario() {}
        Usuario(String nombre,String correo,String claveCifrada,Rol rol){this.nombre=nombre;this.correo=correo;this.claveCifrada=claveCifrada;this.rol=rol;}
    }
    enum Rol { ADMINISTRADOR, DOCENTE, ESTUDIANTE }
    @Entity(name="Evaluacion") @Table(name="evaluaciones")
    static class Evaluacion {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
        @Column(nullable=false) public String nombre;
        @Column(length=4000) public String descripcion;
        @Column(name="tiempo_limite",nullable=false) public int tiempoLimite;
        @Column(name="cantidad_preguntas",nullable=false) public int cantidadPreguntas;
        @Column(nullable=false,columnDefinition="varchar(20) default 'PUBLICADA'") public String estado="PUBLICADA";
        protected Evaluacion() {}
        Evaluacion(String nombre,String descripcion,int tiempoLimite){this.nombre=nombre;this.descripcion=descripcion;this.tiempoLimite=tiempoLimite;}
    }
    @Entity @Table(name="preguntas")
    static class Pregunta {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
        @ManyToOne(optional=false) @JoinColumn(name="evaluacion_id") public Evaluacion evaluacion;
        @Column(nullable=false) public String titulo;
        @Column(length=6000,nullable=false) public String descripcion;
        @Column(name="lenguajes_permitidos",nullable=false) public String lenguajesPermitidos;
        @Column(name="entrada_ejemplo",length=4000) public String entradaEjemplo;
        @Column(nullable=false) public int puntaje;
        protected Pregunta() {}
        Pregunta(Evaluacion e,String titulo,String descripcion,String lenguajes,int puntaje){this.evaluacion=e;this.titulo=titulo;this.descripcion=descripcion;this.lenguajesPermitidos=lenguajes;this.puntaje=puntaje;}
    }
    @Entity @Table(name="casos_prueba")
    static class CasoPrueba {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
        @ManyToOne(optional=false) @JoinColumn(name="pregunta_id") public Pregunta pregunta;
        @Column(name="entrada",length=4000,nullable=false) public String entrada;
        @Column(name="salida_esperada",length=4000,nullable=false) public String salidaEsperada;
        @Column(name="es_publico",nullable=false) public boolean esPublico;
        protected CasoPrueba() {}
        CasoPrueba(Pregunta pregunta,String entrada,String salidaEsperada,boolean esPublico){this.pregunta=pregunta;this.entrada=entrada;this.salidaEsperada=salidaEsperada;this.esPublico=esPublico;}
    }
    @Entity @Table(name="intentos")
    static class Intento {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
        @ManyToOne(optional=false) @JoinColumn(name="evaluacion_id") public Evaluacion evaluacion;
        @ManyToOne(optional=false) @JoinColumn(name="estudiante_id") public Usuario estudiante;
        @Column(name="fecha_inicio",nullable=false) public Instant fechaInicio=Instant.now();
        @Column(name="fecha_fin") public Instant fechaFin;
        @Column(nullable=false) public int puntaje;
        @Column(nullable=false) public String estado="EN_CURSO";
        protected Intento() {}
        Intento(Evaluacion e,Usuario u){evaluacion=e;estudiante=u;}
    }
    @Entity @Table(name="respuestas")
    static class Respuesta {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
        @ManyToOne(optional=false) @JoinColumn(name="intento_id") public Intento intento;
        @ManyToOne(optional=false) @JoinColumn(name="pregunta_id") public Pregunta pregunta;
        @Column(nullable=false) public String lenguaje;
        @Column(length=30000,nullable=false) public String codigo;
        @Column(name="casos_exitosos",nullable=false) public int casosExitosos;
        @Column(name="casos_totales",nullable=false) public int casosTotales;
        @Column(nullable=false) public int puntaje;
        @Column(name="detalle_resultado",length=10000) public String detalleResultado;
        protected Respuesta() {}
        Respuesta(Intento intento,Pregunta pregunta,String lenguaje,String codigo){this.intento=intento;this.pregunta=pregunta;this.lenguaje=lenguaje;this.codigo=codigo;}
    }
}
