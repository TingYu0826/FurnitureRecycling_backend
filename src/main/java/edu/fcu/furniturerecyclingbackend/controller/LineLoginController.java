package edu.fcu.furniturerecyclingbackend.controller;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class LineLoginController {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping("/parse")
    public String parseJson() throws Exception {
        String json = "{\"name\": \"Chris\", \"id\": 123}";
        JsonNode node = objectMapper.readTree(json);
        return node.get("name").asText(); // 直接取值
    }
}
