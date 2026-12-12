package com.myfirstapp.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "service_features")
public class ServiceFeature {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private Service service;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String feature;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    public ServiceFeature() {
    }

    public Long getId() {
        return id;
    }

    public Service getService() {
        return service;
    }

    public void setService(Service service) {
        this.service = service;
    }

    public String getFeature() {
        return feature;
    }

    public void setFeature(String feature) {
        this.feature = feature;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}