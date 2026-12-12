-- Let one app instance set up the schema at a time.
SELECT pg_advisory_xact_lock(75604132);

CREATE TABLE IF NOT EXISTS public.categories (
    code text PRIMARY KEY,
    name text NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS public.products (
    id integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    category_code text NOT NULL REFERENCES public.categories(code),
    brand text NOT NULL CHECK (btrim(brand) <> ''),
    model text NOT NULL CHECK (btrim(model) <> ''),
    price numeric(12, 2) NOT NULL CHECK (price > 0 AND price <> 'NaN'::numeric),
    stock integer NOT NULL CHECK (stock >= 0),
    revision bigint NOT NULL DEFAULT 0
);

-- The component tables reference this pair of columns.
CREATE UNIQUE INDEX IF NOT EXISTS products_id_category ON public.products (id, category_code);

CREATE TABLE IF NOT EXISTS public.processors (
    product_id integer PRIMARY KEY,
    category_code text GENERATED ALWAYS AS ('CPU'::text) STORED,
    socket text NOT NULL CHECK (socket <> '' AND socket = upper(btrim(socket))),
    FOREIGN KEY (product_id, category_code)
        REFERENCES public.products (id, category_code) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS public.motherboards (
    product_id integer PRIMARY KEY,
    category_code text GENERATED ALWAYS AS ('MOTHERBOARD'::text) STORED,
    socket text NOT NULL CHECK (socket <> '' AND socket = upper(btrim(socket))),
    memory_type text NOT NULL CHECK (memory_type <> '' AND memory_type = upper(btrim(memory_type))),
    FOREIGN KEY (product_id, category_code)
        REFERENCES public.products (id, category_code) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS public.memory_kits (
    product_id integer PRIMARY KEY,
    category_code text GENERATED ALWAYS AS ('RAM'::text) STORED,
    memory_type text NOT NULL CHECK (memory_type <> '' AND memory_type = upper(btrim(memory_type))),
    capacity_gb integer NOT NULL CHECK (capacity_gb > 0),
    FOREIGN KEY (product_id, category_code)
        REFERENCES public.products (id, category_code) ON DELETE CASCADE
);

ALTER TABLE public.motherboards
    ADD COLUMN IF NOT EXISTS form_factor text CHECK (form_factor IN ('ATX', 'MICRO_ATX', 'MINI_ITX')),
    ADD COLUMN IF NOT EXISTS memory_slots integer CHECK (memory_slots > 0),
    ADD COLUMN IF NOT EXISTS max_memory_gb integer CHECK (max_memory_gb > 0),
    ADD COLUMN IF NOT EXISTS storage_connections text;

ALTER TABLE public.memory_kits
    ADD COLUMN IF NOT EXISTS module_count integer CHECK (module_count > 0),
    ADD COLUMN IF NOT EXISTS rated_speed integer CHECK (rated_speed > 0);

CREATE TABLE IF NOT EXISTS public.graphics_cards (
    product_id integer PRIMARY KEY,
    category_code text GENERATED ALWAYS AS ('GPU'::text) STORED,
    video_memory_gb integer NOT NULL CHECK (video_memory_gb > 0),
    length_mm integer NOT NULL CHECK (length_mm > 0),
    recommended_psu_watts integer NOT NULL CHECK (recommended_psu_watts > 0),
    eight_pin_connectors integer NOT NULL CHECK (eight_pin_connectors >= 0),
    sixteen_pin_connectors integer NOT NULL CHECK (sixteen_pin_connectors >= 0),
    FOREIGN KEY (product_id, category_code)
        REFERENCES public.products (id, category_code) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS public.power_supplies (
    product_id integer PRIMARY KEY,
    category_code text GENERATED ALWAYS AS ('PSU'::text) STORED,
    watts integer NOT NULL CHECK (watts > 0),
    form_factor text NOT NULL CHECK (form_factor <> '' AND form_factor = upper(btrim(form_factor))),
    eight_pin_connectors integer NOT NULL CHECK (eight_pin_connectors >= 0),
    sixteen_pin_connectors integer NOT NULL CHECK (sixteen_pin_connectors >= 0),
    FOREIGN KEY (product_id, category_code)
        REFERENCES public.products (id, category_code) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS public.pc_cases (
    product_id integer PRIMARY KEY,
    category_code text GENERATED ALWAYS AS ('CASE'::text) STORED,
    board_form_factors text[] NOT NULL CHECK (
        array_ndims(board_form_factors) = 1
        AND cardinality(board_form_factors) > 0
        AND board_form_factors <@ ARRAY['ATX', 'MICRO_ATX', 'MINI_ITX']
    ),
    psu_form_factor text NOT NULL CHECK (psu_form_factor <> '' AND psu_form_factor = upper(btrim(psu_form_factor))),
    max_gpu_length_mm integer NOT NULL CHECK (max_gpu_length_mm > 0),
    FOREIGN KEY (product_id, category_code)
        REFERENCES public.products (id, category_code) ON DELETE CASCADE
);

ALTER TABLE public.pc_cases
    ADD COLUMN IF NOT EXISTS max_cooler_height_mm integer CHECK (max_cooler_height_mm > 0),
    ADD COLUMN IF NOT EXISTS drive_bays text;

CREATE TABLE IF NOT EXISTS public.cpu_coolers (
    product_id integer PRIMARY KEY,
    category_code text GENERATED ALWAYS AS ('COOLER'::text) STORED,
    supported_sockets text NOT NULL CHECK (btrim(supported_sockets) <> ''),
    height_mm integer NOT NULL CHECK (height_mm > 0),
    FOREIGN KEY (product_id, category_code)
        REFERENCES public.products (id, category_code) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS public.storage_drives (
    product_id integer PRIMARY KEY,
    category_code text GENERATED ALWAYS AS ('STORAGE'::text) STORED,
    drive_type text NOT NULL CHECK (drive_type IN ('SSD', 'HDD')),
    capacity_gb integer NOT NULL CHECK (capacity_gb > 0),
    interface_type text NOT NULL CHECK (btrim(interface_type) <> ''),
    form_factor text NOT NULL CHECK (btrim(form_factor) <> ''),
    FOREIGN KEY (product_id, category_code)
        REFERENCES public.products (id, category_code) ON DELETE CASCADE
);

DO $migration$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'products'
          AND column_name = 'socket'
    ) THEN
        INSERT INTO public.processors (product_id, socket)
        SELECT id, socket
        FROM public.products
        WHERE category_code = 'CPU';

        INSERT INTO public.motherboards (product_id, socket, memory_type)
        SELECT id, socket, memory_type
        FROM public.products
        WHERE category_code = 'MOTHERBOARD';

        INSERT INTO public.memory_kits (product_id, memory_type, capacity_gb)
        SELECT id, memory_type, capacity_gb
        FROM public.products
        WHERE category_code = 'RAM';

        ALTER TABLE public.products
            DROP COLUMN socket,
            DROP COLUMN memory_type,
            DROP COLUMN capacity_gb;
    END IF;
END
$migration$;

CREATE OR REPLACE VIEW public.product_catalog AS
SELECT
    product.id, product.category_code, product.brand, product.model,
    product.price, product.stock, product.revision,
    COALESCE(processor.socket, board.socket) AS socket,
    COALESCE(board.memory_type, memory.memory_type) AS memory_type,
    memory.capacity_gb,
    board.form_factor AS board_form_factor, board.memory_slots, board.max_memory_gb,
    memory.module_count, memory.rated_speed,
    gpu.video_memory_gb, gpu.length_mm AS gpu_length_mm, gpu.recommended_psu_watts,
    gpu.eight_pin_connectors AS gpu_eight_pin, gpu.sixteen_pin_connectors AS gpu_sixteen_pin,
    psu.watts AS psu_watts, psu.form_factor AS psu_form_factor,
    psu.eight_pin_connectors AS psu_eight_pin, psu.sixteen_pin_connectors AS psu_sixteen_pin,
    chassis.board_form_factors, chassis.psu_form_factor AS case_psu_form_factor, chassis.max_gpu_length_mm,
    cooler.supported_sockets, cooler.height_mm AS cooler_height_mm,
    drive.drive_type, drive.capacity_gb AS drive_capacity_gb,
    drive.interface_type AS drive_interface, drive.form_factor AS drive_form_factor,
    board.storage_connections, chassis.max_cooler_height_mm, chassis.drive_bays
FROM public.products AS product
LEFT JOIN public.processors AS processor ON processor.product_id = product.id
LEFT JOIN public.motherboards AS board ON board.product_id = product.id
LEFT JOIN public.memory_kits AS memory ON memory.product_id = product.id
LEFT JOIN public.graphics_cards AS gpu ON gpu.product_id = product.id
LEFT JOIN public.power_supplies AS psu ON psu.product_id = product.id
LEFT JOIN public.pc_cases AS chassis ON chassis.product_id = product.id
LEFT JOIN public.cpu_coolers AS cooler ON cooler.product_id = product.id
LEFT JOIN public.storage_drives AS drive ON drive.product_id = product.id;

CREATE TABLE IF NOT EXISTS public.store_users (
    username text PRIMARY KEY,
    password_hash text NOT NULL,
    role text NOT NULL CHECK (role IN ('ROLE_CLIENT', 'ROLE_WORKER', 'ROLE_ADMIN'))
);

CREATE TABLE IF NOT EXISTS public.orders (
    id integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    checkout_key uuid NOT NULL UNIQUE,
    created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE public.orders
    ADD COLUMN IF NOT EXISTS customer_username text REFERENCES public.store_users(username);

ALTER TABLE public.orders
    ADD COLUMN IF NOT EXISTS status text NOT NULL DEFAULT 'NEW'
        CHECK (status IN ('NEW', 'PROCESSING', 'COMPLETED'));

CREATE TABLE IF NOT EXISTS public.order_items (
    order_id integer NOT NULL REFERENCES public.orders(id),
    product_id integer NOT NULL REFERENCES public.products(id),
    product_name text NOT NULL,
    unit_price numeric(12, 2) NOT NULL CHECK (unit_price > 0 AND unit_price <> 'NaN'::numeric),
    quantity integer NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (order_id, product_id)
);

CREATE TEMP TABLE new_categories ON COMMIT DROP AS
WITH inserted AS (
    INSERT INTO public.categories (code, name)
    VALUES
        ('CPU', 'Processors'),
        ('MOTHERBOARD', 'Motherboards'),
        ('RAM', 'Memory kits'),
        ('GPU', 'Graphics cards'),
        ('PSU', 'Power supplies'),
        ('CASE', 'Cases'),
        ('COOLER', 'CPU coolers'),
        ('STORAGE', 'Storage drives')
    ON CONFLICT (code) DO NOTHING
    RETURNING code
)
SELECT code
FROM inserted;

DO $seed$
DECLARE
    part record;
    new_id integer;
BEGIN
    FOR part IN
        SELECT *
        FROM (
            VALUES
                ('CPU', 'Core A6', 12500, 'AMD', 'Ryzen 5 7600 OEM', 14199, 5, 'AM5', NULL, NULL),
                ('CPU', 'Core I6', 11000, 'Intel', 'Core i5-12400F OEM', 11999, 3, 'LGA1700', NULL, NULL),
                ('MOTHERBOARD', 'Board A5', 9000, 'MSI', 'PRO B650M-P', 9999, 4, 'AM5', 'DDR5', NULL),
                ('MOTHERBOARD', 'Board I4', 7500, 'MSI', 'PRO B760M-P DDR4', 8299, 4, 'LGA1700', 'DDR4', NULL),
                ('RAM', 'Memory D5 32', 6000, 'Kingston', 'FURY Beast KF556C36BBEK2-32 (2x16 GB, DDR5-5600 CL36)',
                 49999, 6, NULL, 'DDR5', 32),
                ('RAM', 'Memory D4 16', 3200, 'Kingston', 'FURY Beast KF432C16BBK2/16 (2x8 GB, DDR4-3200 CL16)',
                 21681, 8, NULL, 'DDR4', 16)
        ) AS parts (category_code, old_model, old_price, brand, model, price, stock, socket, memory_type, capacity_gb)
    LOOP
        IF EXISTS (SELECT 1 FROM new_categories WHERE code = part.category_code) THEN
            INSERT INTO public.products (category_code, brand, model, price, stock)
            VALUES (part.category_code, part.brand, part.model, part.price, part.stock)
            RETURNING id INTO new_id;

            CASE part.category_code
                WHEN 'CPU' THEN
                    INSERT INTO public.processors (product_id, socket)
                    VALUES (new_id, part.socket);
                WHEN 'MOTHERBOARD' THEN
                    INSERT INTO public.motherboards (product_id, socket, memory_type)
                    VALUES (new_id, part.socket, part.memory_type);
                WHEN 'RAM' THEN
                    INSERT INTO public.memory_kits (product_id, memory_type, capacity_gb)
                    VALUES (new_id, part.memory_type, part.capacity_gb);
            END CASE;
        ELSE
            UPDATE public.products AS product
            SET brand = part.brand,
                model = part.model,
                revision = product.revision + 1,
                price = CASE WHEN product.price = part.old_price THEN part.price ELSE product.price END
            FROM public.product_catalog AS catalog
            WHERE product.id = catalog.id
              AND catalog.category_code = part.category_code
              AND catalog.brand = 'Grid'
              AND catalog.model = part.old_model
              AND catalog.socket IS NOT DISTINCT FROM part.socket
              AND catalog.memory_type IS NOT DISTINCT FROM part.memory_type
              AND catalog.capacity_gb IS NOT DISTINCT FROM part.capacity_gb;
        END IF;
    END LOOP;
END
$seed$;

UPDATE public.motherboards AS board
SET form_factor = COALESCE(board.form_factor, specs.form_factor),
    memory_slots = COALESCE(board.memory_slots, specs.memory_slots),
    max_memory_gb = COALESCE(board.max_memory_gb, specs.max_memory_gb),
    storage_connections = COALESCE(board.storage_connections, specs.storage_connections)
FROM public.products AS product, (
    VALUES
        ('PRO B650M-P', 'MICRO_ATX', 4, 256, 'SATA, NVMe M.2 2260, NVMe M.2 2280'),
        ('PRO B650-S WIFI', 'ATX', 4, 256, 'SATA, NVMe M.2 2260, NVMe M.2 2280, NVMe M.2 22110'),
        ('PRO B760M-P DDR4', 'MICRO_ATX', 4, 128,
         'SATA, NVMe M.2 2242, NVMe M.2 2260, NVMe M.2 2280, SATA M.2 2242, SATA M.2 2260, SATA M.2 2280')
) AS specs (model, form_factor, memory_slots, max_memory_gb, storage_connections)
WHERE board.product_id = product.id
  AND product.brand = 'MSI'
  AND product.model = specs.model
  AND (
      board.form_factor IS NULL
      OR board.memory_slots IS NULL
      OR board.max_memory_gb IS NULL
      OR board.storage_connections IS NULL
  );

WITH models (model, price, stock, memory_type, capacity_gb, module_count, rated_speed) AS (
    VALUES
        ('FURY Beast KF432C16BBK2/32 (2x16 GB, DDR4-3200 CL16)', 22999, 5, 'DDR4', 32, 2, 3200),
        ('FURY Beast KF556C40BBK2-64 (2x32 GB, DDR5-5600 CL40)', 129800, 3, 'DDR5', 64, 2, 5600)
), new_products AS (
    INSERT INTO public.products (category_code, brand, model, price, stock)
    SELECT 'RAM', 'Kingston', models.model, models.price, models.stock
    FROM models
    WHERE EXISTS (SELECT 1 FROM new_categories WHERE code IN ('RAM', 'GPU', 'PSU', 'CASE'))
      AND NOT EXISTS (
          SELECT 1
          FROM public.products AS product
          WHERE product.category_code = 'RAM'
            AND product.brand = 'Kingston'
            AND product.model = models.model
      )
    RETURNING id, model
)
INSERT INTO public.memory_kits (product_id, memory_type, capacity_gb, module_count, rated_speed)
SELECT product.id, models.memory_type, models.capacity_gb, models.module_count, models.rated_speed
FROM new_products AS product
JOIN models ON models.model = product.model;

UPDATE public.memory_kits AS memory
SET module_count = COALESCE(memory.module_count, specs.module_count),
    rated_speed = COALESCE(memory.rated_speed, specs.rated_speed)
FROM public.products AS product, (
    VALUES
        ('FURY Beast KF556C36BBEK2-32 (2x16 GB, DDR5-5600 CL36)', 2, 5600),
        ('FURY Beast KF552C40BBK2-16 (2x8 GB, DDR5-5200 CL40)', 2, 5200),
        ('FURY Beast KF432C16BBK2/16 (2x8 GB, DDR4-3200 CL16)', 2, 3200),
        ('FURY Beast KF432C16BBK2/32 (2x16 GB, DDR4-3200 CL16)', 2, 3200),
        ('FURY Beast KF556C40BBK2-64 (2x32 GB, DDR5-5600 CL40)', 2, 5600)
) AS specs (model, module_count, rated_speed)
WHERE memory.product_id = product.id
  AND product.brand = 'Kingston'
  AND product.model = specs.model
  AND (memory.module_count IS NULL OR memory.rated_speed IS NULL);

WITH models (
    model, price, stock, video_memory_gb, length_mm, recommended_psu_watts,
    eight_pin_connectors, sixteen_pin_connectors
) AS (
    VALUES
        ('GeForce RTX 5060 8G VENTUS 2X OC', 49299, 5, 8, 197, 550, 1, 0),
        ('GeForce RTX 5070 Ti 16G VENTUS 3X OC', 158999, 3, 16, 303, 750, 0, 1)
), new_products AS (
    INSERT INTO public.products (category_code, brand, model, price, stock)
    SELECT 'GPU', 'MSI', models.model, models.price, models.stock
    FROM models
    WHERE EXISTS (SELECT 1 FROM new_categories WHERE code = 'GPU')
    RETURNING id, model
)
INSERT INTO public.graphics_cards (
    product_id, video_memory_gb, length_mm, recommended_psu_watts, eight_pin_connectors, sixteen_pin_connectors
)
SELECT
    product.id, models.video_memory_gb, models.length_mm, models.recommended_psu_watts,
    models.eight_pin_connectors, models.sixteen_pin_connectors
FROM new_products AS product
JOIN models ON models.model = product.model;

WITH models (model, price, stock, watts, form_factor, eight_pin_connectors, sixteen_pin_connectors) AS (
    VALUES
        ('MAG A550BN', 5875, 6, 550, 'ATX', 2, 0),
        ('MAG A750GL PCIE5', 8390, 5, 750, 'ATX', 3, 1)
), new_products AS (
    INSERT INTO public.products (category_code, brand, model, price, stock)
    SELECT 'PSU', 'MSI', models.model, models.price, models.stock
    FROM models
    WHERE EXISTS (SELECT 1 FROM new_categories WHERE code = 'PSU')
    RETURNING id, model
)
INSERT INTO public.power_supplies (product_id, watts, form_factor, eight_pin_connectors, sixteen_pin_connectors)
SELECT product.id, models.watts, models.form_factor, models.eight_pin_connectors, models.sixteen_pin_connectors
FROM new_products AS product
JOIN models ON models.model = product.model;

WITH models (model, price, stock, board_form_factors, psu_form_factor, max_gpu_length_mm) AS (
    VALUES
        ('MAG FORGE M100A', 3899, 5, ARRAY['MICRO_ATX', 'MINI_ITX'], 'ATX', 300),
        ('MAG FORGE 320R AIRFLOW', 6052, 4, ARRAY['ATX', 'MICRO_ATX', 'MINI_ITX'], 'ATX', 390)
), new_products AS (
    INSERT INTO public.products (category_code, brand, model, price, stock)
    SELECT 'CASE', 'MSI', models.model, models.price, models.stock
    FROM models
    WHERE EXISTS (SELECT 1 FROM new_categories WHERE code = 'CASE')
    RETURNING id, model
)
INSERT INTO public.pc_cases (product_id, board_form_factors, psu_form_factor, max_gpu_length_mm)
SELECT product.id, models.board_form_factors, models.psu_form_factor, models.max_gpu_length_mm
FROM new_products AS product
JOIN models ON models.model = product.model;

UPDATE public.pc_cases AS chassis
SET max_cooler_height_mm = COALESCE(chassis.max_cooler_height_mm, 160),
    drive_bays = COALESCE(chassis.drive_bays, '2.5-inch, 3.5-inch')
FROM public.products AS product
WHERE chassis.product_id = product.id
  AND product.brand = 'MSI'
  AND product.model IN ('MAG FORGE M100A', 'MAG FORGE 320R AIRFLOW')
  AND (chassis.max_cooler_height_mm IS NULL OR chassis.drive_bays IS NULL);

WITH models (brand, model, price, stock, supported_sockets, height_mm) AS (
    VALUES
        ('DeepCool', 'AK400', 3190, 6, 'AM4, AM5, LGA1150, LGA1151, LGA1155, LGA1200, LGA1700, LGA1851', 155),
        ('Thermalright', 'Peerless Assassin 120 SE', 4290, 4,
         'AM4, AM5, LGA1150, LGA1151, LGA1155, LGA1156, LGA1200, LGA1700, LGA1851', 155)
), new_products AS (
    INSERT INTO public.products (category_code, brand, model, price, stock)
    SELECT 'COOLER', models.brand, models.model, models.price, models.stock
    FROM models
    WHERE EXISTS (SELECT 1 FROM new_categories WHERE code = 'COOLER')
    RETURNING id, brand, model
)
INSERT INTO public.cpu_coolers (product_id, supported_sockets, height_mm)
SELECT product.id, models.supported_sockets, models.height_mm
FROM new_products AS product
JOIN models USING (brand, model);

WITH models (brand, model, price, stock, drive_type, capacity_gb, interface_type, form_factor) AS (
    VALUES
        ('Samsung', '990 EVO Plus', 8490, 5, 'SSD', 1000, 'PCIe NVMe', 'M.2 2280'),
        ('Seagate', 'BarraCuda ST2000DM008', 5390, 4, 'HDD', 2000, 'SATA 6 Gb/s', '3.5-inch')
), new_products AS (
    INSERT INTO public.products (category_code, brand, model, price, stock)
    SELECT 'STORAGE', models.brand, models.model, models.price, models.stock
    FROM models
    WHERE EXISTS (SELECT 1 FROM new_categories WHERE code = 'STORAGE')
    RETURNING id, brand, model
)
INSERT INTO public.storage_drives (product_id, drive_type, capacity_gb, interface_type, form_factor)
SELECT product.id, models.drive_type, models.capacity_gb, models.interface_type, models.form_factor
FROM new_products AS product
JOIN models USING (brand, model);

CREATE TABLE IF NOT EXISTS public.catalog_updates (
    name text PRIMARY KEY
);

-- Add the extra parts and stock once per database.
DO $catalog_expansion$
DECLARE
    new_id integer;
BEGIN
    INSERT INTO public.catalog_updates (name)
    VALUES ('expand-component-selection')
    ON CONFLICT (name) DO NOTHING;
    IF NOT FOUND THEN
        RETURN;
    END IF;

    UPDATE public.products
    SET stock = LEAST(stock::bigint + 5, 2147483647),
        revision = revision + 1
    WHERE stock > 0
      AND stock < 2147483647;

    IF NOT EXISTS (
        SELECT 1
        FROM public.products
        WHERE category_code = 'CPU'
          AND lower(brand) = 'amd'
          AND lower(model) = 'ryzen 7 7700 oem'
    ) THEN
        INSERT INTO public.products (category_code, brand, model, price, stock)
        VALUES ('CPU', 'AMD', 'Ryzen 7 7700 OEM', 20990, 10)
        RETURNING id INTO new_id;

        INSERT INTO public.processors (product_id, socket)
        VALUES (new_id, 'AM5');
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM public.products
        WHERE category_code = 'MOTHERBOARD'
          AND lower(brand) = 'msi'
          AND lower(model) = 'pro b650-s wifi'
    ) THEN
        INSERT INTO public.products (category_code, brand, model, price, stock)
        VALUES ('MOTHERBOARD', 'MSI', 'PRO B650-S WIFI', 13990, 9)
        RETURNING id INTO new_id;

        INSERT INTO public.motherboards (
            product_id, socket, memory_type, form_factor, memory_slots, max_memory_gb, storage_connections
        )
        VALUES (new_id, 'AM5', 'DDR5', 'ATX', 4, 256, 'SATA, NVMe M.2 2260, NVMe M.2 2280, NVMe M.2 22110');
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM public.products
        WHERE category_code = 'RAM'
          AND lower(brand) = 'kingston'
          AND lower(model) = 'fury beast kf552c40bbk2-16 (2x8 gb, ddr5-5200 cl40)'
    ) THEN
        INSERT INTO public.products (category_code, brand, model, price, stock)
        VALUES ('RAM', 'Kingston', 'FURY Beast KF552C40BBK2-16 (2x8 GB, DDR5-5200 CL40)', 9990, 12)
        RETURNING id INTO new_id;

        INSERT INTO public.memory_kits (product_id, memory_type, capacity_gb, module_count, rated_speed)
        VALUES (new_id, 'DDR5', 16, 2, 5200);
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM public.products
        WHERE category_code = 'GPU'
          AND lower(brand) = 'sapphire'
          AND lower(model) = 'pulse radeon rx 7600 8gb'
    ) THEN
        INSERT INTO public.products (category_code, brand, model, price, stock)
        VALUES ('GPU', 'Sapphire', 'PULSE Radeon RX 7600 8GB', 28990, 8)
        RETURNING id INTO new_id;

        INSERT INTO public.graphics_cards (
            product_id, video_memory_gb, length_mm, recommended_psu_watts, eight_pin_connectors, sixteen_pin_connectors
        )
        VALUES (new_id, 8, 240, 550, 1, 0);
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM public.products
        WHERE category_code = 'PSU'
          AND lower(brand) = 'msi'
          AND lower(model) = 'mag a650bn'
    ) THEN
        INSERT INTO public.products (category_code, brand, model, price, stock)
        VALUES ('PSU', 'MSI', 'MAG A650BN', 6990, 12)
        RETURNING id INTO new_id;

        INSERT INTO public.power_supplies (product_id, watts, form_factor, eight_pin_connectors, sixteen_pin_connectors)
        VALUES (new_id, 650, 'ATX', 2, 0);
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM public.products
        WHERE category_code = 'CASE'
          AND lower(brand) = 'msi'
          AND lower(model) = 'mag forge 112r'
    ) THEN
        INSERT INTO public.products (category_code, brand, model, price, stock)
        VALUES ('CASE', 'MSI', 'MAG FORGE 112R', 4990, 9)
        RETURNING id INTO new_id;

        INSERT INTO public.pc_cases (
            product_id, board_form_factors, psu_form_factor, max_gpu_length_mm, max_cooler_height_mm, drive_bays
        )
        VALUES (new_id, ARRAY['ATX', 'MICRO_ATX', 'MINI_ITX'], 'ATX', 330, 160, '2.5-inch, 3.5-inch');
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM public.products
        WHERE category_code = 'COOLER'
          AND lower(brand) = 'deepcool'
          AND lower(model) = 'ag400'
    ) THEN
        INSERT INTO public.products (category_code, brand, model, price, stock)
        VALUES ('COOLER', 'DeepCool', 'AG400', 2490, 14)
        RETURNING id INTO new_id;

        INSERT INTO public.cpu_coolers (product_id, supported_sockets, height_mm)
        VALUES (new_id, 'AM4, AM5, LGA1150, LGA1151, LGA1155, LGA1200, LGA1700, LGA1851', 150);
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM public.products
        WHERE category_code = 'STORAGE'
          AND lower(brand) = 'crucial'
          AND lower(model) = 'mx500 ct500mx500ssd1'
    ) THEN
        INSERT INTO public.products (category_code, brand, model, price, stock)
        VALUES ('STORAGE', 'Crucial', 'MX500 CT500MX500SSD1', 4590, 13)
        RETURNING id INTO new_id;

        INSERT INTO public.storage_drives (product_id, drive_type, capacity_gb, interface_type, form_factor)
        VALUES (new_id, 'SSD', 500, 'SATA 6 Gb/s', '2.5-inch');
    END IF;
END
$catalog_expansion$;
