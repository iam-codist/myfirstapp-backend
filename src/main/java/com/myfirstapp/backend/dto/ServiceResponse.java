package com.myfirstapp.backend.dto;

import java.util.List;

public record ServiceResponse(
        Long id,
        String slug,
        String title,
        String description,
        List<String> features,
        String icon,
        String accent) {
}