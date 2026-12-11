package com.cms.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class KeepAlive {

    @Value("${RENDER_EXTERNAL_URL:}")
    private String url;

    @Scheduled(fixedRate = 180000) // every 3 minutes
    public void ping() {
        if (url.isBlank()) return; // does nothing on local machine
        try {
            new RestTemplate().getForObject(url, String.class);
        } catch (Exception ignored) {
            // a 404 is fine, the request still reaches Render
        }
    }
}
