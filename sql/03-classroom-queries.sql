-- INNER JOIN returns one row per matching service and feature.
SELECT s.slug, f.feature
FROM services AS s
INNER JOIN service_features AS f ON f.service_id = s.id
ORDER BY s.id, f.sort_order, f.id;

-- LEFT JOIN keeps every service. Count the feature ID to get zero for a service with no features.
SELECT s.slug, COUNT(f.id) AS feature_count
FROM services AS s
LEFT JOIN service_features AS f ON f.service_id = s.id
GROUP BY s.id, s.slug
ORDER BY s.id;

-- The correlated subquery checks whether each service has at least one feature.
SELECT s.slug, s.title
FROM services AS s
WHERE EXISTS (
    SELECT 1
    FROM service_features AS f
    WHERE f.service_id = s.id
)
ORDER BY s.id;
