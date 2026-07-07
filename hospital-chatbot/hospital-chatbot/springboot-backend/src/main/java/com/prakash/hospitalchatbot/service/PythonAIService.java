package com.prakash.hospitalchatbot.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class PythonAIService {

    @Value("${python.ai.url}")
    private String pythonUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    public Map<String, String> suggestDoctor(String symptoms) {
        String url = pythonUrl + "/suggest-doctor";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, String> body = Map.of("symptoms", symptoms);
        HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
            Map<String, Object> result = response.getBody();

            Map<String, String> output = new HashMap<>();
            String type = String.valueOf(result.get("type"));
            output.put("type", type);

            if ("general".equals(type)) {
                output.put("message", String.valueOf(result.get("message")));
            } else {
                output.put("specialization", String.valueOf(result.get("specialization")));
                output.put("reason", String.valueOf(result.get("reason")));
            }
            return output;

        } catch (Exception e) {
            // Python service down -> default fallback
            Map<String, String> fallback = new HashMap<>();
            fallback.put("type", "symptom");
            fallback.put("specialization", "General Physician");
            fallback.put("reason", "AI service unavailable, default doctor shown");
            return fallback;
        }
    }
}
