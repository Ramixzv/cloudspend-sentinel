-- =====================================================================
-- CloudSpend Sentinel - V2: catálogo fijo de servicios cloud
-- =====================================================================
INSERT INTO servicios_cloud (codigo, nombre, categoria, mide_utilizacion) VALUES
    ('EC2',        'Amazon EC2',        'COMPUTO',        TRUE),
    ('RDS',        'Amazon RDS',        'BASE_DE_DATOS',  TRUE),
    ('S3',         'Amazon S3',         'ALMACENAMIENTO', FALSE),
    ('CLOUDFRONT', 'Amazon CloudFront', 'RED_CDN',        FALSE);
