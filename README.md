# Batalla Naval - Mini proyecto 4

Juego de escritorio para una persona contra la máquina, hecho con Java 21 y JavaFX 21, según el enunciado de Fundamentos de Programación Orientada a Eventos.

## Ejecutar

Requiere JDK 21 y Maven 3.9+.

```sh
mvn javafx:run
```

## Juego

Prepara la flota humana en el tablero izquierdo. Selecciona un barco y la orientación; luego pulsa una casilla o arrastra el barco desde la lista hasta el tablero. La previsualización indica si la ubicación es válida. La flota estándar es: 1 portaaviones (4), 2 submarinos (3), 3 destructores (2) y 4 fragatas (1). El computador ubica su flota aleatoriamente. Antes de iniciar puedes mostrar su tablero de verificación. Durante la partida, dispara en el tablero rival: el agua pasa el turno y los aciertos permiten otro disparo. La máquina dispara de forma autónoma con una pausa visual entre jugadas. El botón Nueva partida permite reiniciar desde la interfaz.

Al abrir la aplicación se puede continuar una partida incompleta guardada o empezar una nueva.

## Estructura

- `model`: tablero, barcos, estados y resultados.
- `view`: interfaz gráfica JavaFX con FXML y estilos CSS.
- `controller`: reglas, turnos y coordinación.
- `ai`: estrategia intercambiable para seleccionar disparos.
- `persistence`: fachada de guardado y recuperación.

## Persistencia

Cada colocación o disparo guarda la partida serializada en `data/partida.ser` (incluye tableros, fase, turno e historial) y actualiza `data/perfil.txt` con el nickname, barcos hundidos, estado y turno actual.

## Requisitos de diseño

MVC; listas, matrices, mapa de flota e historial con cola; Javadoc; excepciones comprobadas (`PlacementException`) y no comprobadas; figuras 2D JavaFX; patrones Builder (`FleetBuilder`), Strategy (`ShotStrategy`) y Facade (`SaveGameFacade`). No se usa Singleton.

## Trabajo académico

El enunciado también requiere colaboración de tres estudiantes, ramas/commits/PR por estudiante y sustentación. Organicen ese proceso con su grupo y asegúrense de poder explicar y modificar el código presentado.
