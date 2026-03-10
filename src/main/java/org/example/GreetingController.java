package org.example;

import java.util.concurrent.atomic.AtomicLong;

@RestController
public class GreetingController {

    private static final String template = "Hello, %s!";
    private final AtomicLong counter = new AtomicLong();

    @GetMapping("/greeting")
    public String greeting(@RequestParam(value = "name", defaultValue = "World") String name) {
        return String.format("<h1>%s</h1><p>Request #%d</p>", 
                           String.format(template, name), 
                           counter.incrementAndGet());
    }
}
