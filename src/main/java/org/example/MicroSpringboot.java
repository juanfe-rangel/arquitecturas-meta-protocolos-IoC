package org.example;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class MicroSpringboot {

    private static Map<String, ControllerMethod> controllerMethods = new HashMap<>();
    private static String staticFilesPath = "src/main/resources/static";

    static class ControllerMethod {
        Object instance;
        Method method;

        ControllerMethod(Object instance, Method method) {
            this.instance = instance;
            this.method = method;
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.out.println("Usage: java MicroSpringboot <ControllerClassName> [<ControllerClassName2> ...]");
            System.out.println("Or: java MicroSpringboot --scan (to scan classpath for @RestController)");
            return;
        }

        System.out.println("Loading REST controllers and their methods:");

        if (args[0].equals("--scan")) {
            scanForControllers();
        } else {
            for (String className : args) {
                loadController(className);
            }
        }

        System.out.println("\nRegistered endpoints:");
        for (String path : controllerMethods.keySet()) {
            System.out.println("  " + path);
        }

        startServer(8080);
    }

    private static void loadController(String className) throws Exception {
        Class<?> c = Class.forName(className);

        if (c.isAnnotationPresent(RestController.class)) {
            Object instance = c.getDeclaredConstructor().newInstance();
            
            for (Method m : c.getDeclaredMethods()) {
                if (m.isAnnotationPresent(GetMapping.class)) {
                    GetMapping annotation = m.getAnnotation(GetMapping.class);
                    String path = annotation.value();
                    controllerMethods.put(path, new ControllerMethod(instance, m));
                    System.out.println("  Mapped: " + path + " -> " + c.getSimpleName() + "." + m.getName() + "()");
                }
            }
        }
    }

    private static void scanForControllers() throws Exception {
        System.out.println("Scanning classpath for @RestController classes...");
        
        String classPath = System.getProperty("java.class.path");
        String[] paths = classPath.split(File.pathSeparator);
        
        for (String path : paths) {
            File file = new File(path);
            if (file.isDirectory()) {
                scanDirectory(file, "");
            }
        }
    }

    private static void scanDirectory(File directory, String packageName) throws Exception {
        File[] files = directory.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isDirectory()) {
                String newPackage = packageName.isEmpty() ? file.getName() : packageName + "." + file.getName();
                scanDirectory(file, newPackage);
            } else if (file.getName().endsWith(".class")) {
                String className = packageName + "." + file.getName().replace(".class", "");
                try {
                    loadController(className);
                } catch (Exception e) {
                }
            }
        }
    }

    private static void startServer(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        
        server.createContext("/", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                String requestPath = exchange.getRequestURI().getPath();
                String query = exchange.getRequestURI().getQuery();
                
                System.out.println("\nRequest: " + exchange.getRequestMethod() + " " + requestPath + 
                                 (query != null ? "?" + query : ""));

                // Handle controller methods
                if (controllerMethods.containsKey(requestPath)) {
                    handleControllerMethod(exchange, requestPath, query);
                } 
                // Handle static files
                else if (requestPath.endsWith(".html") || requestPath.endsWith(".png")) {
                    handleStaticFile(exchange, requestPath);
                }
                // 404 Not Found
                else {
                    String response = "404 Not Found - Path: " + requestPath;
                    exchange.sendResponseHeaders(404, response.getBytes().length);
                    OutputStream os = exchange.getResponseBody();
                    os.write(response.getBytes());
                    os.close();
                }
            }
        });

        server.setExecutor(null);
        server.start();
        System.out.println("\n===========================================");
        System.out.println("Server started on http://localhost:" + port);
        System.out.println("===========================================\n");
    }

    private static void handleControllerMethod(HttpExchange exchange, String path, String query) throws IOException {
        try {
            ControllerMethod cm = controllerMethods.get(path);
            Method method = cm.method;
            Object instance = cm.instance;

            // Parse query parameters
            Map<String, String> params = parseQueryParams(query);

            // Prepare method parameters
            Parameter[] parameters = method.getParameters();
            Object[] args = new Object[parameters.length];

            for (int i = 0; i < parameters.length; i++) {
                Parameter param = parameters[i];
                if (param.isAnnotationPresent(RequestParam.class)) {
                    RequestParam requestParam = param.getAnnotation(RequestParam.class);
                    String paramName = requestParam.value();
                    String defaultValue = requestParam.defaultValue();
                    
                    String value = params.get(paramName);
                    if (value == null || value.isEmpty()) {
                        value = defaultValue;
                    }
                    args[i] = value;
                }
            }

            // Invoke method
            Object result = method.invoke(instance, args);
            String response = result.toString();

            // Send response
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, response.getBytes("UTF-8").length);
            OutputStream os = exchange.getResponseBody();
            os.write(response.getBytes("UTF-8"));
            os.close();

            System.out.println("Response: 200 OK - " + response);

        } catch (Exception e) {
            e.printStackTrace();
            String response = "500 Internal Server Error: " + e.getMessage();
            exchange.sendResponseHeaders(500, response.getBytes().length);
            OutputStream os = exchange.getResponseBody();
            os.write(response.getBytes());
            os.close();
        }
    }

    private static void handleStaticFile(HttpExchange exchange, String requestPath) throws IOException {
        Path filePath = Paths.get(staticFilesPath + requestPath);
        
        if (Files.exists(filePath) && !Files.isDirectory(filePath)) {
            byte[] fileContent = Files.readAllBytes(filePath);
            
            // Set content type
            String contentType = "text/html";
            if (requestPath.endsWith(".png")) {
                contentType = "image/png";
            } else if (requestPath.endsWith(".jpg") || requestPath.endsWith(".jpeg")) {
                contentType = "image/jpeg";
            }
            
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, fileContent.length);
            OutputStream os = exchange.getResponseBody();
            os.write(fileContent);
            os.close();
            
            System.out.println("Response: 200 OK - Static file: " + requestPath);
        } else {
            String response = "404 Not Found - File: " + requestPath;
            exchange.sendResponseHeaders(404, response.getBytes().length);
            OutputStream os = exchange.getResponseBody();
            os.write(response.getBytes());
            os.close();
        }
    }

    private static Map<String, String> parseQueryParams(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null || query.isEmpty()) {
            return params;
        }

        String[] pairs = query.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf("=");
            try {
                if (idx > 0) {
                    String key = URLDecoder.decode(pair.substring(0, idx), "UTF-8");
                    String value = URLDecoder.decode(pair.substring(idx + 1), "UTF-8");
                    params.put(key, value);
                }
            } catch (UnsupportedEncodingException e) {
                e.printStackTrace();
            }
        }
        return params;
    }
}