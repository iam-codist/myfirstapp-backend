package com.myfirstapp.backend.repository;

import com.myfirstapp.backend.entity.ServiceFeature;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceFeatureRepository
        extends JpaRepository<ServiceFeature, Long> {

    // Find Features by Service ID

    List<ServiceFeature> findByService_IdOrderBySortOrderAscIdAsc(
            Long serviceId);

    // Find Features by Service Slug

    List<ServiceFeature> findByService_Slug(String slug);

    // Count Features by Service ID

    long countByService_Id(Long serviceId);

}