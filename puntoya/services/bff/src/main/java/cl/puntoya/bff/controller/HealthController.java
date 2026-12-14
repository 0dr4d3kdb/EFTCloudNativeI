package cl.puntoya.bff.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class HealthController {
    @GetMapping("/api/health")
    public Map<String, Object> health() {
        Map<String, Object> res = new HashMap<String, Object>();
        res.put("status", "ok");
        res.put("service", "bff");
        return res;
    }
}
