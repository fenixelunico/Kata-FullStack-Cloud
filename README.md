
# Kata FullStack Cloud

Plataforma demostrativa de evaluaciones de programación con Java 21, Spring Boot, React, TypeScript, PostgreSQL y ejecución aislada mediante Docker. Interfaz en español con roles **ADMINISTRADOR**, **DOCENTE** y **ESTUDIANTE**.

## Inicio rápido en Windows + VS Code

**Requisitos:** Java 21, Maven 3.9+, Docker Desktop en modo Linux containers, Node.js 22 LTS y npm. Abrir **esta carpeta completa** en VS Code.

1. En Docker Desktop, esperar a que el motor esté funcionando.
2. Terminal 1: `cd database` y `docker compose up -d` (PostgreSQL en **localhost:5433**, para no interferir con el proyecto anterior en 5432).
3. Terminal 2: desde la raíz del proyecto, preparar imágenes una sola vez:
   ```powershell
   docker pull eclipse-temurin:21-jdk
   docker pull node:22-alpine
   docker pull python:3.12-alpine
   docker build -t kata-typescript:1 -f executor/Dockerfile.typescript executor
   docker build -t kata-cobol:1 -f executor/Dockerfile.cobol executor
   ```
4. Terminal 3: `cd backend` y `mvn spring-boot:run`. Esperar a que aparezca `Started PlataformaApplication`.
5. Terminal 4: `cd frontend`, `npm ci`, `npm run dev`.
6. Abrir **http://localhost:5173**. El backend escucha en http://localhost:8080.

### Usuarios de demostración (solo entorno local)

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | admin@kata.local | Admin2026! |
| Docente | docente@kata.local | Docente2026! |
| Estudiante | estudiante@kata.local | Estudiante2026! |

Los usuarios se insertan solo cuando la tabla `usuarios` está vacía.

En una base de datos nueva se crean dos evaluaciones de demostración, con dos preguntas cada una y soporte para Java, JavaScript, Python, TypeScript y COBOL.

## Ejemplos de ejecución

Ejemplos para la pregunta «Sumar dos números».

Entrada para probar: `3 7` → salida: `10`.

**Ejemplo en Java:**

```java
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        int a = scanner.nextInt();
        int b = scanner.nextInt();
        System.out.println(a + b);
    }
}
```

**Ejemplo en JavaScript:**

```javascript
const fs = require('fs');
const [a, b] = fs.readFileSync(0, 'utf8').trim().split(/\s+/).map(Number);
console.log(a + b);
```

**Ejemplo en Python:**

```python
a, b = map(int, input().split())
print(a + b)
```

**Ejemplo en TypeScript:**

```typescript
import * as fs from 'fs';

const entrada: string = fs.readFileSync(0, 'utf8').trim();
const [a, b]: number[] = entrada.split(/\s+/).map(Number);

console.log(a + b);
```

**Ejemplo en COBOL:**

```cobol
identification division.
program-id. suma.

data division.
working-storage section.
01 entrada pic X(100).
01 texto1 pic X(20).
01 texto2 pic X(20).
01 numero1 pic S9(9).
01 numero2 pic S9(9).
01 resultado pic S9(10).
01 salida pic -(10)9.

procedure division.
    accept entrada.

    unstring entrada
        delimited by all space
        into texto1 texto2
    end-unstring.

    compute numero1 = function numval(texto1).
    compute numero2 = function numval(texto2).
    compute resultado = numero1 + numero2.

    move resultado to salida.
    display function trim(salida).
    stop run.

```

## Estructura

- `backend/`: API REST, seguridad por roles, persistencia y ejecutor Docker.
- `frontend/`: React + TypeScript + Monaco Editor.
- `database/`: PostgreSQL 17 y volumen persistente.
- `executor/`: Dockerfiles para la ejecución de TypeScript y COBOL.

## Tablas en español

Hibernate crea al arrancar: `usuarios`, `evaluaciones`, `preguntas`, `casos_prueba`, `intentos` y `respuestas`. Los nombres de las columnas de negocio también están en español.

## Comandos de comprobación

```powershell
java -version
mvn -version
docker version
node --version
npm --version
```

Desde la raíz del proyecto, para ejecutar las pruebas unitarias:

```powershell
cd backend
mvn test
```

Desde la raíz del proyecto, para comprobar la compilación del frontend:

```powershell
cd frontend
npm run build
```

## Importante

Este es un proyecto local demostrativo. El backend se ejecuta **en Windows**, para que los directorios temporales sean visibles para Docker Desktop cuando se montan en contenedores.

## Detener la aplicación

Detener el frontend y el backend con `Ctrl + C` en sus respectivas terminales.

Desde la carpeta `database` ejecutar:

```powershell
docker compose stop
```

Los datos de PostgreSQL se conservan al detener los contenedores.