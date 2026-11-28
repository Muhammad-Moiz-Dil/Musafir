package com.controller;

import com.dto.response.MapsKeyResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Frontend configuration that must not be hard-coded in JavaScript (the Maps key lives in application.properties). */
@RestController
@RequestMapping("/api/config")
public class ConfigController {

    @Value("${google.maps.api-key}")
    private String mapsApiKey;

    @GetMapping("/maps-key")
    public MapsKeyResponse getMapsKey() {
        return new MapsKeyResponse(mapsApiKey);
    }
}
