package com.kata.plataforma;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;
@Configuration
class DatosIniciales {
    @Bean @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="kata.demo",havingValue="true",matchIfMissing=true) CommandLineRunner cargar(Usuarios usuarios,Evaluaciones evaluaciones,Preguntas preguntas,Casos casos,PasswordEncoder encoder){return args->{
        if(usuarios.count()==0){
            usuarios.save(new Modelo.Usuario("Administrador Demo","admin@kata.local",encoder.encode("Admin2026!"),Modelo.Rol.ADMINISTRADOR));
            usuarios.save(new Modelo.Usuario("Docente Demo","docente@kata.local",encoder.encode("Docente2026!"),Modelo.Rol.DOCENTE));
            usuarios.save(new Modelo.Usuario("Estudiante Demo","estudiante@kata.local",encoder.encode("Estudiante2026!"),Modelo.Rol.ESTUDIANTE));
        }
        if(evaluaciones.count()>0)return;
        String lenguajes="java,javascript,python,typescript,cobol";
        var java=evaluaciones.save(new Modelo.Evaluacion("Fundamentos de programación","Ejercicios de entrada, salida, ciclos y condiciones.",45));
        var mayor=preguntas.save(new Modelo.Pregunta(java,"Encontrar el mayor","La primera línea contiene N. La segunda contiene N enteros separados por espacios. Imprime el mayor. Ejemplo: entrada 4\n3 5 1 8, salida 8.",lenguajes,50));
        mayor.entradaEjemplo="4\n3 5 1 8";preguntas.save(mayor);
        casos.save(new Modelo.CasoPrueba(mayor,"4\n3 5 1 8\n","8",true));casos.save(new Modelo.CasoPrueba(mayor,"3\n-8 -2 -9\n","-2",false));casos.save(new Modelo.CasoPrueba(mayor,"1\n42\n","42",false));
        var suma=preguntas.save(new Modelo.Pregunta(java,"Sumar dos números","Lee dos números enteros separados por un espacio e imprime su suma.",lenguajes,50));
        suma.entradaEjemplo="3 7";preguntas.save(suma);
        casos.save(new Modelo.CasoPrueba(suma,"3 7\n","10",true));casos.save(new Modelo.CasoPrueba(suma,"-5 2\n","-3",false));casos.save(new Modelo.CasoPrueba(suma,"0 0\n","0",false));
        java.cantidadPreguntas=2;evaluaciones.save(java);
        var cloud=evaluaciones.save(new Modelo.Evaluacion("Assessment Full Stack Cloud","Práctica de lógica para procesos de movilidad interna.",60));
        var par=preguntas.save(new Modelo.Pregunta(cloud,"Par o impar","Lee un entero e imprime PAR si es par o IMPAR si es impar.",lenguajes,50));
        par.entradaEjemplo="8";preguntas.save(par);
        casos.save(new Modelo.CasoPrueba(par,"8\n","PAR",true));casos.save(new Modelo.CasoPrueba(par,"7\n","IMPAR",false));casos.save(new Modelo.CasoPrueba(par,"-4\n","PAR",false));
        var cuadrado=preguntas.save(new Modelo.Pregunta(cloud,"Cuadrado de un número","Lee un entero e imprime su cuadrado.",lenguajes,50));
        cuadrado.entradaEjemplo="5";preguntas.save(cuadrado);
        casos.save(new Modelo.CasoPrueba(cuadrado,"5\n","25",true));casos.save(new Modelo.CasoPrueba(cuadrado,"-3\n","9",false));casos.save(new Modelo.CasoPrueba(cuadrado,"0\n","0",false));
        cloud.cantidadPreguntas=2;evaluaciones.save(cloud);
    };}
}
