# MicroSpringboot - Java Web Server with IoC

## Description

MicroSpringboot is a minimalist web server built in Java that implements an IoC (Inversion of Control) framework using Java's reflection capabilities. The server is capable of:

- Serving HTML pages and PNG images
- Loading POJOs as REST controllers using reflection
- Supporting @RestController, @GetMapping, and @RequestParam annotations
- Handling multiple non-concurrent requests
- Automatically scanning the classpath to discover controllers

## Implemented Features

### Annotations

- **@RestController**: Marks a class as a REST controller
- **@GetMapping(value="/path")**: Maps a method to an HTTP GET route
- **@RequestParam(value="name", defaultValue="default")**: Captures query string parameters

### Execution Modes

#### Mode 1: Load specific controllers from command line

```bash
java -cp target/classes org.example.MicroSpringboot org.example.HelloController org.example.GreetingController
```

This mode explicitly loads the controllers specified as arguments.

#### Mode 2: Automatic classpath scanning

```bash
java -cp target/classes org.example.MicroSpringboot --scan
```

This mode automatically scans the classpath looking for all classes annotated with @RestController.

## Compilation

```bash
mvn clean compile
```

## Project Structure

```
src/
├── main/
│   ├── java/org/example/
│   │   ├── MicroSpringboot.java      # Main web server with IoC
│   │   ├── RestController.java       # @RestController annotation
│   │   ├── GetMapping.java           # @GetMapping annotation
│   │   ├── RequestParam.java         # @RequestParam annotation
│   │   ├── HelloController.java      # Example controller
│   │   └── GreetingController.java   # Controller with parameters
│   └── resources/static/
│       ├── index.html                # Example HTML page
│       └── test.png                  # Example PNG image
```

## Example Controllers

### HelloController

```java
@RestController
public class HelloController {
    @GetMapping("/")
    public String index() {
        return "<h1>Greetings from Spring Boot!</h1>";
    }

    @GetMapping("/hello")
    public String hello() {
        return "<h1>Hello World!</h1>";
    }
}
```

### GreetingController

```java
@RestController
public class GreetingController {
    @GetMapping("/greeting")
    public String greeting(@RequestParam(value = "name", defaultValue = "World") String name) {
        return String.format("Hello, %s!", name);
    }
}
```

## Available Endpoints

### REST Controllers
- `http://localhost:8080/` - Home page
- `http://localhost:8080/hello` - Simple greeting
- `http://localhost:8080/pi` - PI value
- `http://localhost:8080/greeting` - Greeting with default value
- `http://localhost:8080/greeting?name=Juan` - Personalized greeting

### Static Files
- `http://localhost:8080/index.html` - Demo HTML page
- `http://localhost:8080/test.png` - Test PNG image

## Usage Examples

### Start the server (command mode)

```bash
mvn clean compile
java -cp target/classes org.example.MicroSpringboot org.example.HelloController org.example.GreetingController
```

### Start the server (scan mode)

```bash
mvn clean compile
java -cp target/classes org.example.MicroSpringboot --scan
```

### Test the endpoints

```bash
# Root endpoint
curl http://localhost:8080/

# Personalized greeting
curl http://localhost:8080/greeting?name=Maria

# Static file
curl http://localhost:8080/index.html
```

## How the IoC Framework Works

1. **Controller Loading**: The framework uses reflection to load classes annotated with @RestController
2. **Method Scanning**: It searches for methods annotated with @GetMapping and registers them in a route map
3. **Parameter Injection**: When a request arrives, the framework extracts parameters from the query string and injects them into methods using @RequestParam
4. **Dynamic Invocation**: It uses reflection to invoke the corresponding method with the correct parameters
5. **HTTP Response**: Converts the result to String and returns it as an HTTP response

## Technical Details

- **Port**: 8080 (default)
- **HTTP Server**: com.sun.net.httpserver.HttpServer (built-in JDK)
- **Concurrency**: Multiple non-concurrent requests
- **Supported file types**: HTML, PNG, JPEG
- **Encoding**: UTF-8

## Requirements

- Java 8 or higher
- Maven 3.x

## authors
juan felipe rangel rodriguez
