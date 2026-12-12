package com.myfirstapp.backend.controller;

import com.myfirstapp.backend.dto.ServiceResponse;
import com.myfirstapp.backend.service.ServiceCatalog;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/services")
public class ServiceController {

    private final ServiceCatalog catalog;

    public ServiceController(ServiceCatalog catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public List<ServiceResponse> list() {
        return catalog.list();
    }

    @GetMapping("/{slug}")
    public ServiceResponse findBySlug(@PathVariable String slug) {
        return catalog.findBySlug(slug);
    }
}
