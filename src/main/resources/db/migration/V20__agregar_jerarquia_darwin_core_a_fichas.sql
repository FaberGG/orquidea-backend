-- SCRUM-61: jerarquía taxonómica completa con términos Darwin Core (DwC). Entre los campos taxonómicos solo el
-- nombre científico sigue siendo obligatorio; los demás admiten nulos mientras se completan.
ALTER TABLE fichas_taxonomicas
    ALTER COLUMN orden DROP NOT NULL,
    ALTER COLUMN familia DROP NOT NULL,
    ALTER COLUMN genero DROP NOT NULL,
    ALTER COLUMN nombre_comun DROP NOT NULL,
    ADD COLUMN id_nombre_cientifico    VARCHAR(300),
    ADD COLUMN reino                   VARCHAR(20),
    ADD COLUMN filo                    VARCHAR(100),
    ADD COLUMN clase                   VARCHAR(100),
    ADD COLUMN epiteto_especifico      VARCHAR(100),
    ADD COLUMN epiteto_infraespecifico VARCHAR(100),
    -- Mismos reinos de los reportes (V8), sin DESCONOCIDO: una ficha publicada siempre sabe a qué reino pertenece
    ADD CONSTRAINT ck_fichas_reino CHECK (reino IN ('ANIMALIA', 'PLANTAE', 'FUNGI'));

-- Las fichas existentes se completan solo con lo que se deduce sin margen de error de su categoría y su nombre
-- científico. Lo que no se puede deducir (filo y clase de plantas y hongos, epíteto infraespecífico, id global)
-- queda nulo para completarlo al editar la ficha.
UPDATE fichas_taxonomicas
SET reino = CASE categoria
                WHEN 'AVE' THEN 'ANIMALIA'
                WHEN 'INSECTO' THEN 'ANIMALIA'
                WHEN 'MAMIFERO' THEN 'ANIMALIA'
                WHEN 'REPTIL' THEN 'ANIMALIA'
                WHEN 'ANFIBIO' THEN 'ANIMALIA'
                WHEN 'PLANTA' THEN 'PLANTAE'
                WHEN 'HONGO' THEN 'FUNGI'
            END,
    filo = CASE categoria
               WHEN 'AVE' THEN 'Chordata'
               WHEN 'MAMIFERO' THEN 'Chordata'
               WHEN 'REPTIL' THEN 'Chordata'
               WHEN 'ANFIBIO' THEN 'Chordata'
               WHEN 'INSECTO' THEN 'Arthropoda'
           END,
    clase = CASE categoria
                WHEN 'AVE' THEN 'Aves'
                WHEN 'MAMIFERO' THEN 'Mammalia'
                WHEN 'REPTIL' THEN 'Reptilia'
                WHEN 'ANFIBIO' THEN 'Amphibia'
                WHEN 'INSECTO' THEN 'Insecta'
            END,
    -- Segunda palabra de un binomio limpio ("Thraupis episcopus" -> "episcopus"); "Thraupis sp." queda nulo
    epiteto_especifico = substring(nombre_cientifico FROM '^[A-Z][a-z]+ ([a-z][a-z-]+)(\s|$)');
