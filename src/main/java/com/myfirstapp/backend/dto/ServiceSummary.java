package com.myfirstapp.backend.dto;

public record ServiceSummary(String slug, String title, int featureCount) {

    public static ServiceSummary from(ServiceResponse service) {
        return new ServiceSummary(service.slug(), service.title(), service.features().size());
    }
}
