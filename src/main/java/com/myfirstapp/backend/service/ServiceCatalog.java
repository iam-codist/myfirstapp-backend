package com.myfirstapp.backend.service;

import com.myfirstapp.backend.dto.ServiceResponse;
import com.myfirstapp.backend.entity.Service;
import com.myfirstapp.backend.entity.ServiceFeature;
import com.myfirstapp.backend.exception.ServiceNotFoundException;
import com.myfirstapp.backend.repository.ServiceRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Transactional(readOnly = true)
public class ServiceCatalog {

    private final ServiceRepository repository;

    public ServiceCatalog(ServiceRepository repository) {
        this.repository = repository;
    }

    public List<ServiceResponse> list() {
        return repository.findAllWithFeatures().stream().map(this::toResponse).toList();
    }

    public ServiceResponse findBySlug(String slug) {
        return repository.findBySlugWithFeatures(slug)
                .map(this::toResponse)
                .orElseThrow(() -> new ServiceNotFoundException(slug));
    }

    private ServiceResponse toResponse(Service service) {
        return new ServiceResponse(
                service.getId(), service.getSlug(), service.getTitle(), service.getDescription(),
                service.getFeatures().stream().map(ServiceFeature::getFeature).toList(),
                service.getIcon(), service.getAccent());
    }
}
