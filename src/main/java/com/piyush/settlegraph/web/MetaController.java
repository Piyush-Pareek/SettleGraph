package com.piyush.settlegraph.web;

import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.Map;

/** Tells the web page whether it is running in demo mode, so it can warn that data resets. */
@RestController
public class MetaController {

    private final Environment env;

    public MetaController(Environment env) {
        this.env = env;
    }

    @GetMapping("/meta")
    public Map<String, Object> meta() {
        boolean demo = Arrays.asList(env.getActiveProfiles()).contains("demo");
        return Map.of("demo", demo);
    }
}
