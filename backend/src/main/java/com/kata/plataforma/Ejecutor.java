package com.kata.plataforma;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.*;
import java.util.concurrent.*;

@Service
class Ejecutor {
    @Value("${kata.ejecutor.habilitado:true}") boolean habilitado;
    @Value("${kata.ejecutor.imagen.java}") String imagenJava;
    @Value("${kata.ejecutor.imagen.javascript}") String imagenJs;
    @Value("${kata.ejecutor.imagen.python}") String imagenPy;
    @Value("${kata.ejecutor.imagen.typescript}") String imagenTs;
    @Value("${kata.ejecutor.imagen.cobol}") String imagenCobol;
    record Resultado(boolean exitoso,String salida,String error,boolean tiempoAgotado) {}
    private final Semaphore cupos=new Semaphore(2);
    private static final int LIMITE_SALIDA=16000;
    private static final int TIEMPO_SEGUNDOS=15;

    Resultado ejecutar(String lenguaje,String codigo,String entrada) {
        if(!habilitado)throw motorNoDisponible();
        if(codigo==null||codigo.isBlank()||codigo.length()>30000)return new Resultado(false,"","El código es obligatorio (máximo 30.000 caracteres)",false);
        if(entrada!=null&&entrada.length()>4000)return new Resultado(false,"","Entrada demasiado larga",false);
        if(lenguaje==null)return new Resultado(false,"","Lenguaje no soportado",false);
        String imagen,archivo,comando;
        switch(lenguaje.toLowerCase(Locale.ROOT)) {
            case "java" -> {imagen=imagenJava;archivo="Main.java";comando="javac -d /tmp /workspace/Main.java && java -Xmx64m -cp /tmp Main < /workspace/entrada.txt";}
            case "javascript" -> {imagen=imagenJs;archivo="main.js";comando="node /workspace/main.js < /workspace/entrada.txt";}
            case "python" -> {imagen=imagenPy;archivo="main.py";comando="python /workspace/main.py < /workspace/entrada.txt";}
            case "typescript" -> {imagen=imagenTs;archivo="main.ts";comando="tsc --target es2020 --module commonjs --skipLibCheck --outDir /tmp /workspace/main.ts && node /tmp/main.js < /workspace/entrada.txt";}
            case "cobol" -> {imagen=imagenCobol;archivo="main.cob";comando="cobc -x -free /workspace/main.cob -o /tmp/main && /tmp/main < /workspace/entrada.txt";}
            default -> {return new Resultado(false,"","Lenguaje no soportado",false);}
        }
        if(!cupos.tryAcquire())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Ejecutor ocupado. Intenta nuevamente.");
        Path carpeta=null;
        Process proceso=null;
        ExecutorService lector=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"kata-salida-docker");t.setDaemon(true);return t;});
        String contenedor="kata-"+UUID.randomUUID();
        try {
            carpeta=Files.createTempDirectory("kata-codigo-");
            Files.writeString(carpeta.resolve(archivo),codigo,StandardCharsets.UTF_8);
            Files.writeString(carpeta.resolve("entrada.txt"),entrada==null?"":entrada,StandardCharsets.UTF_8);
            try {
                Files.setPosixFilePermissions(carpeta,PosixFilePermissions.fromString("rwxr-xr-x"));
                Files.setPosixFilePermissions(carpeta.resolve(archivo),PosixFilePermissions.fromString("rw-r--r--"));
                Files.setPosixFilePermissions(carpeta.resolve("entrada.txt"),PosixFilePermissions.fromString("rw-r--r--"));
            }catch(UnsupportedOperationException ignored) { /* Windows usa ACL. */ }
            var orden=new ArrayList<>(List.of("docker","run","--name",contenedor,"--rm","--pull","never","--network","none","--read-only","--cap-drop","ALL","--security-opt","no-new-privileges","--pids-limit","64","--memory","384m","--cpus","0.5","--user","65534:65534","--tmpfs","/tmp:rw,exec,nosuid,size=96m","--mount","type=bind,source="+carpeta.toAbsolutePath()+",target=/workspace,readonly",imagen,"sh","-c",comando));
            proceso=new ProcessBuilder(orden).redirectErrorStream(true).start();
            Process docker=proceso;
            Future<String> salida=lector.submit(()->{
                try(var stream=docker.getInputStream()){
                    byte[] bytes=stream.readNBytes(LIMITE_SALIDA+1);
                    stream.transferTo(OutputStream.nullOutputStream());
                    return new String(bytes,StandardCharsets.UTF_8);
                }
            });
            if(!proceso.waitFor(TIEMPO_SEGUNDOS,TimeUnit.SECONDS)) {
                eliminarContenedor(contenedor);
                proceso.destroyForcibly();
                return new Resultado(false,"","Tiempo de ejecución agotado (15 segundos). Revisa posibles bucles infinitos.",true);
            }
            String texto=salida.get(2,TimeUnit.SECONDS);
            if(texto.length()>LIMITE_SALIDA)texto=texto.substring(0,LIMITE_SALIDA)+"\n[Salida truncada]";
            if(proceso.exitValue()==125 || proceso.exitValue()==126 || proceso.exitValue()==127)throw motorNoDisponible();
            return proceso.exitValue()==0?new Resultado(true,texto.stripTrailing(),"",false):new Resultado(false,"",texto.stripTrailing(),false);
        }catch(InterruptedException ex){
            Thread.currentThread().interrupt();
            eliminarContenedor(contenedor);
            throw motorNoDisponible();
        }catch(ResponseStatusException ex){
            throw ex;
        }catch(Exception ex){
            eliminarContenedor(contenedor);
            throw motorNoDisponible();
        }finally{
            if(proceso!=null&&proceso.isAlive())proceso.destroyForcibly();
            lector.shutdownNow();
            cupos.release();
            if(carpeta!=null){try(var archivos=Files.walk(carpeta)){archivos.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.deleteIfExists(p);}catch(IOException ignored){}});}catch(IOException ignored){}}
        }
    }
    private ResponseStatusException motorNoDisponible(){
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Motor no disponible. Verifica Docker y las imágenes.");
    }
    private void eliminarContenedor(String nombre){
        try {
            Process p=new ProcessBuilder("docker","rm","-f",nombre).redirectErrorStream(true).start();
            if(!p.waitFor(5,TimeUnit.SECONDS))p.destroyForcibly();
        }catch(Exception ignored){ /* Si Docker no responde, el operador debe revisar los contenedores. */ }
    }
}
