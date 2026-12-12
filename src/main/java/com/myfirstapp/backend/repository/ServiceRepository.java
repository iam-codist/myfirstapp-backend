package com.myfirstapp.backend.repository;

import com.myfirstapp.backend.entity.Service;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ServiceRepository
        extends JpaRepository<Service, Long> {

    // Derived Query Methods

    Optional<Service> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Service> findByTitleContainingIgnoreCase(String title);

    List<Service> findAllByOrderByTitleAsc();

    List<Service> findAllByOrderByIdDesc();

    // JPQL Query

    @Query("""
            SELECT s
            FROM Service s
            WHERE LOWER(s.title)
            LIKE LOWER(CONCAT('%', :keyword, '%'))
            """)
    List<Service> searchServices(
            @Param("keyword") String keyword);

    // Native SQL Query

    @Query(value = """
            SELECT *
            FROM services
            WHERE title ILIKE CONCAT('%', :keyword, '%')
            """, nativeQuery = true)
    List<Service> searchServicesNative(
            @Param("keyword") String keyword);

    // Fetch Services with Features

    @Query("""
            SELECT DISTINCT s
            FROM Service s
            LEFT JOIN FETCH s.features
            ORDER BY s.id
            """)
    List<Service> findAllWithFeatures();

    // Fetch Individual Service with Features

    @Query("""
            SELECT DISTINCT s
            FROM Service s
            LEFT JOIN FETCH s.features
            WHERE s.slug = :slug
            """)
    Optional<Service> findBySlugWithFeatures(
            @Param("slug") String slug);

}