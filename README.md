# genealogia-api

Servicio Spring Boot que consulta la API pública de WikiTree para buscar personas y sus antepasados.

## Requisitos

- Java 17 o superior
- Maven 3.9 o superior

## Arrancar

```
mvn spring-boot:run
```

El servicio queda en http://localhost:8080.

## Endpoints

Buscar personas (hace falta al menos `nombre` o `apellido`):

```
GET /api/personas?nombre=Samuel&apellido=Clemens
GET /api/personas?apellido=Clemens&lugar=Missouri&limite=50
```

Parámetros: `nombre`, `apellido`, `lugar` (lugar de nacimiento), `nacimiento` (AAAA-MM-DD),
`limite` (1 a 100, por defecto 20), `inicio` (para paginar, por defecto 0).

Antepasados de una persona, a partir de la `clave` que devuelve la búsqueda:

```
GET /api/personas/Clemens-1/antepasados?generaciones=4
```

Cada persona trae `padreId` y `madreId`, que enlazan con el `id` de otra persona de la misma respuesta.

## Configuración

En `src/main/resources/application.properties`:

- `wikitree.base-url`: dirección de la API.
- `wikitree.app-id`: identificador que WikiTree pide a cada aplicación. Sin él limita mucho las peticiones.

## Límites conocidos

- WikiTree solo devuelve perfiles públicos. Las personas vivas no aparecen.
- Es un árbol colaborativo: solo contiene lo que alguien haya subido.
- Para añadir otra base de datos, implementa `FuenteGenealogica`.
