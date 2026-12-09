package com.kata.plataforma;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.*;
import java.util.stream.*;
@RestController @RequestMapping("/api")
class Api {
    private final Usuarios usuarios;private final Evaluaciones evaluaciones;private final Preguntas preguntas;
    private final Casos casos;private final Intentos intentos;private final Respuestas respuestas;private final Ejecutor ejecutor;private final PasswordEncoder encoder;
    Api(Usuarios u,Evaluaciones e,Preguntas p,Casos c,Intentos i,Respuestas r,Ejecutor x,PasswordEncoder encoder){usuarios=u;evaluaciones=e;preguntas=p;casos=c;intentos=i;respuestas=r;ejecutor=x;this.encoder=encoder;}
    record Perfil(Long id,String nombre,String correo,String rol) {}
    record UsuarioEntrada(@NotBlank String nombre,@Email @NotBlank String correo,@NotBlank @Size(min=10,max=72) String clave,@NotNull Modelo.Rol rol) {}
    record EvaluacionEntrada(@NotBlank String nombre,String descripcion,@Min(1) @Max(240) int tiempoLimite) {}
    record PreguntaEntrada(@NotBlank String titulo,@NotBlank String descripcion,@NotBlank @Pattern(regexp="(java|javascript|python|typescript|cobol)(,(java|javascript|python|typescript|cobol))*") String lenguajesPermitidos,@Min(1) @Max(100) int puntaje,@Size(max=4000) String entradaEjemplo) {}
    record CasoEntrada(@NotNull @Size(max=4000) String entrada,@NotNull @Size(max=4000) String salidaEsperada,boolean esPublico) {}
    record CodigoEntrada(@NotBlank String lenguaje,@NotBlank String codigo) {}
    record PruebaEntrada(@NotBlank String lenguaje,@NotBlank String codigo,String entrada) {}
    record CasoResultado(boolean exitoso,String entrada,String esperado,String obtenido,String error) {}
    record Calificacion(int exitosos,int total,int puntaje,List<CasoResultado> casos) {}
    private Modelo.Usuario actual(Authentication a){return usuarios.findByCorreo(a.getName()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));}
    private Modelo.Evaluacion evaluacion(Long id){return evaluaciones.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Evaluación no encontrada"));}
    private Modelo.Pregunta pregunta(Long id){return preguntas.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Pregunta no encontrada"));}
    private Modelo.Intento intento(Long id,Authentication a){
        var i=intentos.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Intento no encontrado"));
        if(!i.estudiante.correo.equals(a.getName()) && a.getAuthorities().stream().noneMatch(x->x.getAuthority().equals("ROLE_ADMINISTRADOR")||x.getAuthority().equals("ROLE_DOCENTE")))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return i;
    }
    private void vigente(Modelo.Intento i){
        if(!i.estado.equals("EN_CURSO"))throw new ResponseStatusException(HttpStatus.CONFLICT,"La evaluación ya terminó");
        if(Instant.now().isAfter(i.fechaInicio.plusSeconds(i.evaluacion.tiempoLimite*60L)))throw new ResponseStatusException(HttpStatus.CONFLICT,"Tiempo límite agotado; finaliza la evaluación");
    }
    @GetMapping("/administracion/usuarios") List<Perfil> listarUsuarios(){return usuarios.findAll().stream().map(u->new Perfil(u.id,u.nombre,u.correo,u.rol.name())).toList();}
    @PostMapping("/administracion/usuarios") @Transactional Perfil crearUsuario(@Valid @RequestBody UsuarioEntrada d){
        String correo=d.correo().strip().toLowerCase(Locale.ROOT);
        if(usuarios.findByCorreo(correo).isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"El correo ya está registrado");
        var u=usuarios.save(new Modelo.Usuario(d.nombre().strip(),correo,encoder.encode(d.clave()),d.rol()));
        return new Perfil(u.id,u.nombre,u.correo,u.rol.name());
    }
    @GetMapping("/perfil") Perfil perfil(Authentication a){var u=actual(a);return new Perfil(u.id,u.nombre,u.correo,u.rol.name());}
    @GetMapping("/evaluaciones") List<Modelo.Evaluacion> listar(Authentication a){return evaluaciones.findAll().stream().filter(e->!esEstudiante(a)||"PUBLICADA".equals(e.estado)||intentos.findByEstudianteIdOrderByIdDesc(actual(a).id).stream().anyMatch(i->i.evaluacion.id.equals(e.id)&&i.estado.equals("EN_CURSO"))).toList();}
    private boolean esEstudiante(Authentication a){return a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_ESTUDIANTE"));}
    @GetMapping("/evaluaciones/{id}") Modelo.Evaluacion detalle(@PathVariable Long id,Authentication a){return visible(id,a);}
    private Modelo.Evaluacion visible(Long id,Authentication a){var e=evaluacion(id);if(esEstudiante(a)&&!"PUBLICADA".equals(e.estado)&&intentos.findByEstudianteIdOrderByIdDesc(actual(a).id).stream().noneMatch(i->i.evaluacion.id.equals(id)))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Evaluación no disponible");return e;}
    // No se entregan los resultados esperados de los casos ocultos al candidato.
    @GetMapping("/evaluaciones/{id}/preguntas") List<Map<String,Object>> listarPreguntas(@PathVariable Long id,Authentication a){
        visible(id,a);return preguntas.findByEvaluacionIdOrderById(id).stream().map(p->Map.<String,Object>of("id",p.id,"titulo",p.titulo,"descripcion",p.descripcion,"lenguajesPermitidos",p.lenguajesPermitidos,"puntaje",p.puntaje,"entradaEjemplo",p.entradaEjemplo==null?"":p.entradaEjemplo)).toList();
    }
    @PostMapping("/gestion/evaluaciones") @Transactional Modelo.Evaluacion crearEvaluacion(@Valid @RequestBody EvaluacionEntrada d){var e=new Modelo.Evaluacion(d.nombre(),d.descripcion(),d.tiempoLimite());e.estado="BORRADOR";return evaluaciones.save(e);}
    @PostMapping("/gestion/evaluaciones/{id}/preguntas") @Transactional Modelo.Pregunta crearPregunta(@PathVariable Long id,@Valid @RequestBody PreguntaEntrada d){
        var e=editable(id);var p=preguntas.save(new Modelo.Pregunta(e,d.titulo(),d.descripcion(),d.lenguajesPermitidos(),d.puntaje()));p.entradaEjemplo=d.entradaEjemplo()==null?"":d.entradaEjemplo();preguntas.save(p);e.cantidadPreguntas=(int)preguntas.countByEvaluacionId(id);evaluaciones.save(e);return p;
    }
    @PutMapping("/gestion/preguntas/{id}/typescript") @Transactional Modelo.Pregunta habilitarTypescript(@PathVariable Long id){
        var p=pregunta(id);editable(p.evaluacion.id);
        if(Arrays.stream(p.lenguajesPermitidos.split(",")).map(String::trim).noneMatch("typescript"::equalsIgnoreCase)){
            p.lenguajesPermitidos=p.lenguajesPermitidos+",typescript";
            preguntas.save(p);
        }
        return p;
    }
    @PutMapping("/gestion/preguntas/{id}/cobol") @Transactional Modelo.Pregunta habilitarCobol(@PathVariable Long id){
        var p=pregunta(id);editable(p.evaluacion.id);
        if(Arrays.stream(p.lenguajesPermitidos.split(",")).map(String::trim).noneMatch("cobol"::equalsIgnoreCase)){
            p.lenguajesPermitidos+=",cobol";
            preguntas.save(p);
        }
        return p;
    }
    record EjemploEntrada(@NotNull @Size(max=4000) String entradaEjemplo) {}
    @PutMapping("/gestion/preguntas/{id}/ejemplo") @Transactional Modelo.Pregunta actualizarEjemplo(@PathVariable Long id,@Valid @RequestBody EjemploEntrada d){
        var p=pregunta(id);editable(p.evaluacion.id);p.entradaEjemplo=d.entradaEjemplo();return preguntas.save(p);
    }
    @PostMapping("/gestion/preguntas/{id}/casos") @Transactional Modelo.CasoPrueba crearCaso(@PathVariable Long id,@Valid @RequestBody CasoEntrada d){var p=pregunta(id);editable(p.evaluacion.id);if(casos.findByPreguntaIdOrderById(id).size()>=10)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Máximo 10 casos por pregunta");return casos.save(new Modelo.CasoPrueba(p,d.entrada(),d.salidaEsperada(),d.esPublico()));}
    @GetMapping("/gestion/preguntas/{id}/casos") List<Modelo.CasoPrueba> casosGestion(@PathVariable Long id){pregunta(id);return casos.findByPreguntaIdOrderById(id);}
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entidad;
    private Modelo.Evaluacion bloquear(Long id){
        var e=evaluaciones.bloquear(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Evaluación no encontrada"));
        entidad.refresh(e,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);return e;
    }
    static void validarEdicion(String estado,boolean tieneIntentos){
        if(tieneIntentos || !"BORRADOR".equals(estado))throw new ResponseStatusException(HttpStatus.CONFLICT,"Solo se editan borradores sin intentos. Duplica la evaluación si necesitas cambios.");
    }
    private Modelo.Evaluacion editable(Long id){var e=bloquear(id);validarEdicion(e.estado,intentos.existsByEvaluacionId(id));return e;}
    @PutMapping("/gestion/evaluaciones/{id}") @Transactional Modelo.Evaluacion editarEvaluacion(@PathVariable Long id,@Valid @RequestBody EvaluacionEntrada d){
        var e=editable(id);e.nombre=d.nombre();e.descripcion=d.descripcion();e.tiempoLimite=d.tiempoLimite();return evaluaciones.save(e);
    }
    @PutMapping("/gestion/evaluaciones/{id}/estado/{estado}") @Transactional Modelo.Evaluacion cambiarEstado(@PathVariable Long id,@PathVariable String estado){
        var e=bloquear(id);
        if(!List.of("BORRADOR","PUBLICADA","ARCHIVADA").contains(estado))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Estado inválido");
        if(estado.equals("BORRADOR")&&intentos.existsByEvaluacionId(id))throw new ResponseStatusException(HttpStatus.CONFLICT,"La evaluación tiene intentos");
        if(estado.equals("PUBLICADA")){
            var lista=preguntas.findByEvaluacionIdOrderById(id);
            if(lista.isEmpty()||lista.stream().anyMatch(p->casos.findByPreguntaIdOrderById(p.id).isEmpty()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Agrega preguntas y casos antes de publicar");
        }
        e.estado=estado;return evaluaciones.save(e);
    }
    @DeleteMapping("/gestion/evaluaciones/{id}") @Transactional Map<String,String> eliminarEvaluacion(@PathVariable Long id){
        var e=editable(id);for(var p:preguntas.findByEvaluacionIdOrderById(id))borrarPregunta(p);evaluaciones.delete(e);return Map.of("message","Evaluación eliminada");
    }
    private void borrarPregunta(Modelo.Pregunta p){casos.deleteAll(casos.findByPreguntaIdOrderById(p.id));casos.flush();preguntas.delete(p);preguntas.flush();}
    @DeleteMapping("/gestion/preguntas/{id}") @Transactional Map<String,String> eliminarPregunta(@PathVariable Long id){
        var p=pregunta(id);var e=editable(p.evaluacion.id);borrarPregunta(p);e.cantidadPreguntas=(int)preguntas.countByEvaluacionId(e.id);return Map.of("message","Pregunta eliminada");
    }
    @PutMapping("/gestion/preguntas/{id}") @Transactional Modelo.Pregunta editarPregunta(@PathVariable Long id,@Valid @RequestBody PreguntaEntrada d){
        var p=pregunta(id);editable(p.evaluacion.id);p.titulo=d.titulo();p.descripcion=d.descripcion();p.puntaje=d.puntaje();p.entradaEjemplo=d.entradaEjemplo();p.lenguajesPermitidos=d.lenguajesPermitidos();return preguntas.save(p);
    }
    @PutMapping("/gestion/casos/{id}") @Transactional Modelo.CasoPrueba editarCaso(@PathVariable Long id,@Valid @RequestBody CasoEntrada d){
        var c=casos.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Caso no encontrado"));editable(c.pregunta.evaluacion.id);c.entrada=d.entrada();c.salidaEsperada=d.salidaEsperada();c.esPublico=d.esPublico();return casos.save(c);
    }
    @DeleteMapping("/gestion/casos/{id}") @Transactional Map<String,String> eliminarCaso(@PathVariable Long id){
        var c=casos.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Caso no encontrado"));editable(c.pregunta.evaluacion.id);casos.delete(c);return Map.of("message","Caso eliminado");
    }
    @PostMapping("/gestion/evaluaciones/{id}/duplicar") @Transactional Modelo.Evaluacion duplicar(@PathVariable Long id){
        var original=bloquear(id);var copia=new Modelo.Evaluacion(original.nombre+" (copia)",original.descripcion,original.tiempoLimite);copia.estado="BORRADOR";evaluaciones.save(copia);
        for(var p:preguntas.findByEvaluacionIdOrderById(id)){
            var nueva=new Modelo.Pregunta(copia,p.titulo,p.descripcion,p.lenguajesPermitidos,p.puntaje);nueva.entradaEjemplo=p.entradaEjemplo;preguntas.save(nueva);
            for(var c:casos.findByPreguntaIdOrderById(p.id))casos.save(new Modelo.CasoPrueba(nueva,c.entrada,c.salidaEsperada,c.esPublico));
            copia.cantidadPreguntas++;
        }
        return evaluaciones.save(copia);
    }
    @PostMapping("/estudiante/evaluaciones/{id}/iniciar") @Transactional Map<String,Object> iniciar(@PathVariable Long id,Authentication a){var e=bloquear(id);var u=actual(a);var anterior=intentos.findByEstudianteIdOrderByIdDesc(u.id).stream().filter(t->t.evaluacion.id.equals(id)&&t.estado.equals("EN_CURSO")&&Instant.now().isBefore(t.fechaInicio.plusSeconds(e.tiempoLimite*60L))).findFirst();if(anterior.isEmpty() && (!"PUBLICADA".equals(e.estado)||preguntas.findByEvaluacionIdOrderById(id).isEmpty()||preguntas.findByEvaluacionIdOrderById(id).stream().anyMatch(p->casos.findByPreguntaIdOrderById(p.id).isEmpty())))throw new ResponseStatusException(HttpStatus.CONFLICT,"Evaluación no disponible");var i=anterior.orElseGet(()->intentos.save(new Modelo.Intento(e,u)));return Map.of("id",i.id,"fechaInicio",i.fechaInicio,"tiempoLimite",i.evaluacion.tiempoLimite);}
    @GetMapping("/estudiante/intentos") List<Map<String,Object>> misIntentos(Authentication a){return intentos.findByEstudianteIdOrderByIdDesc(actual(a).id).stream().map(i->resumen(i)).toList();}
    @GetMapping("/estudiante/intentos/{id}") Map<String,Object> verIntento(@PathVariable Long id,Authentication a){var i=intento(id,a);return Map.of("intento",resumen(i),"respuestas",respuestas.findByIntentoIdOrderById(id).stream().map(this::resumenRespuesta).toList());}
    @PostMapping("/estudiante/intentos/{id}/preguntas/{preguntaId}/probar") Map<String,Object> probar(@PathVariable Long id,@PathVariable Long preguntaId,@Valid @RequestBody PruebaEntrada d,Authentication a){
        var i=intento(id,a);vigente(i);var p=pregunta(preguntaId);verificarPregunta(i,p,d.lenguaje());
        if(respuestas.findByIntentoIdAndPreguntaId(id,preguntaId).isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"Esta pregunta ya fue enviada");
        var salida=ejecutor.ejecutar(d.lenguaje(),d.codigo(),d.entrada());
        return Map.of("exitoso",salida.exitoso(),"salida",salida.salida(),"error",salida.error(),"tiempoAgotado",salida.tiempoAgotado());
    }
    @PostMapping("/estudiante/intentos/{id}/preguntas/{preguntaId}/enviar") @Transactional Map<String,Object> enviar(@PathVariable Long id,@PathVariable Long preguntaId,@Valid @RequestBody CodigoEntrada d,Authentication a){
        var i=intento(id,a);entidad.refresh(i,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);vigente(i);var p=pregunta(preguntaId);verificarPregunta(i,p,d.lenguaje());
        if(respuestas.findByIntentoIdAndPreguntaId(id,preguntaId).isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"Esta pregunta ya fue enviada");
        var cal=calificar(p,d.lenguaje(),d.codigo());
        var r=new Modelo.Respuesta(i,p,d.lenguaje(),d.codigo());r.casosExitosos=cal.exitosos();r.casosTotales=cal.total();r.puntaje=cal.puntaje();
        r.detalleResultado=cal.casos().stream().map(c->(c.exitoso()?"OK: ":"ERROR: ")+c.error()).collect(Collectors.joining(" | "));
        respuestas.save(r);i.puntaje=respuestas.findByIntentoIdOrderById(id).stream().mapToInt(x->x.puntaje).sum();return Map.of("preguntaId",p.id,"exitosos",cal.exitosos(),"total",cal.total(),"puntaje",cal.puntaje(),"puntajeMaximo",p.puntaje,"casos",cal.casos());
    }
    @PostMapping("/estudiante/intentos/{id}/finalizar") @Transactional Map<String,Object> finalizar(@PathVariable Long id,Authentication a){
        var i=intento(id,a);entidad.refresh(i,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);if(i.estado.equals("FINALIZADO"))return resumen(i);
        i.fechaFin=Instant.now();var limite=i.fechaInicio.plusSeconds(i.evaluacion.tiempoLimite*60L);if(i.fechaFin.isAfter(limite))i.fechaFin=limite;i.estado="FINALIZADO";i.puntaje=respuestas.findByIntentoIdOrderById(id).stream().mapToInt(r->r.puntaje).sum();intentos.save(i);return resumen(i);
    }
    private void verificarPregunta(Modelo.Intento i,Modelo.Pregunta p,String lenguaje){
        if(!p.evaluacion.id.equals(i.evaluacion.id))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"La pregunta no pertenece a esta evaluación");
        if(Arrays.stream(p.lenguajesPermitidos.split(",")).map(String::trim).noneMatch(l->l.equalsIgnoreCase(lenguaje)))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Lenguaje no permitido");
    }
    private Calificacion calificar(Modelo.Pregunta p,String lenguaje,String codigo){
        var pruebas=casos.findByPreguntaIdOrderById(p.id);
        if(pruebas.isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"La pregunta no tiene casos de prueba");
        var resultados=new ArrayList<CasoResultado>();int correctos=0;
        for(var caso:pruebas){
            var ejecucion=ejecutor.ejecutar(lenguaje,codigo,caso.entrada);
            boolean correcto=ejecucion.exitoso()&&normalizar(ejecucion.salida()).equals(normalizar(caso.salidaEsperada));
            if(correcto)correctos++;
            resultados.add(new CasoResultado(correcto,caso.esPublico?caso.entrada:"[oculto]",caso.esPublico?caso.salidaEsperada:"[oculto]",caso.esPublico?ejecucion.salida():"[oculto]",caso.esPublico?ejecucion.error():(correcto?"":"Caso oculto no superado")));
        }
        return new Calificacion(correctos,pruebas.size(),calcularPuntaje(correctos,pruebas.size(),p.puntaje),resultados);
    }
    static int calcularPuntaje(int correctos,int total,int maximo){
        if(total==0)return 0;
        return correctos*maximo/total;
    }
    static String normalizar(String texto){return texto==null?"":texto.replace("\r\n","\n").strip();}
    private Map<String,Object> resumen(Modelo.Intento i){
        int maximo=preguntas.findByEvaluacionIdOrderById(i.evaluacion.id).stream().mapToInt(p->p.puntaje).sum();
        var m=new LinkedHashMap<String,Object>();m.put("id",i.id);m.put("evaluacionId",i.evaluacion.id);m.put("evaluacion",i.evaluacion.nombre);m.put("estudiante",i.estudiante.nombre);m.put("estado",i.estado);m.put("puntaje",i.puntaje);m.put("puntajeMaximo",maximo);m.put("porcentaje",maximo==0?0:Math.round(i.puntaje*100.0/maximo));m.put("fechaInicio",i.fechaInicio);m.put("fechaFin",i.fechaFin);m.put("tiempoLimite",i.evaluacion.tiempoLimite);
        long fin=(i.fechaFin==null?Instant.now():i.fechaFin).toEpochMilli();
        m.put("segundosConsumidos",Math.max(0,(fin-i.fechaInicio.toEpochMilli())/1000));
        var rr=respuestas.findByIntentoIdOrderById(i.id);
        m.put("preguntasCorrectas",(int)rr.stream().filter(r->r.casosTotales>0&&r.casosExitosos==r.casosTotales).count());
        m.put("preguntasIncorrectas",(int)rr.stream().filter(r->r.casosTotales==0||r.casosExitosos<r.casosTotales).count());
        m.put("preguntasSinResponder",Math.max(0,(int)preguntas.countByEvaluacionId(i.evaluacion.id)-rr.size()));
        m.put("respuestas",rr.stream().map(this::resumenRespuesta).toList());return m;
    }
    private Map<String,Object> resumenRespuesta(Modelo.Respuesta r){return Map.of("preguntaId",r.pregunta.id,"titulo",r.pregunta.titulo,"lenguaje",r.lenguaje,"codigo",r.codigo,"puntaje",r.puntaje,"puntajeMaximo",r.pregunta.puntaje,"casosExitosos",r.casosExitosos,"casosTotales",r.casosTotales);}
}
