BEGIN;

WITH inserted_services AS (
    INSERT INTO services (slug, title, description, icon, accent)
    SELECT seed.slug, seed.title, seed.description, seed.icon, seed.accent
    FROM (VALUES
    ('web', 'Web Development', 'We build modern, responsive and scalable web applications.', 'globe', 'bg-orange-200 text-neutral-900'),
    ('mobile', 'Mobile Development', 'We develop reliable and user-friendly mobile applications.', 'smartphone', 'bg-lime-200 text-neutral-900'),
    ('cloud', 'Cloud Solutions', 'We help businesses build secure and scalable cloud infrastructure.', 'cloud', 'bg-sky-200 text-neutral-900'),
    ('ai', 'AI & Automation', 'Intelligent business automation solutions.', 'bot', 'bg-amber-200 text-neutral-900')
    ) AS seed(slug, title, description, icon, accent)
    WHERE seed.slug <> 'ai' OR NOT EXISTS (
        SELECT 1 FROM services WHERE slug = 'ai-automation'
    )
    ON CONFLICT (slug) DO NOTHING
    RETURNING id, slug
)
INSERT INTO service_features (service_id, feature, sort_order)
SELECT service.id, seed.feature, seed.sort_order
FROM inserted_services AS service
JOIN (VALUES
    ('web', 'Frontend Development', 1),
    ('web', 'Backend Development', 2),
    ('web', 'E-commerce Solutions', 3),
    ('web', 'API Integration', 4),
    ('mobile', 'Android Development', 1),
    ('mobile', 'iOS Development', 2),
    ('mobile', 'Cross-platform Applications', 3),
    ('mobile', 'Mobile UI/UX', 4),
    ('cloud', 'Cloud Migration', 1),
    ('cloud', 'AWS Solutions', 2),
    ('cloud', 'DevOps', 3),
    ('cloud', 'Infrastructure Management', 4),
    ('ai', 'Generative AI', 1),
    ('ai', 'AI Agents', 2),
    ('ai', 'Workflow Automation', 3)
) AS seed(slug, feature, sort_order) ON seed.slug = service.slug;

COMMIT;
