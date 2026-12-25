-- ADR 0032: what a piece is within its category, and a category for kurta and kurti sets.
-- Existing items keep their category and have no type until the user picks one.
ALTER TABLE clothing_items
    DROP CONSTRAINT ck_clothing_items__category,
    ADD COLUMN clothing_type text,
    ADD CONSTRAINT ck_clothing_items__category CHECK (category IN (
        'TOP', 'BOTTOM', 'DRESS', 'KURTA_SET', 'OUTERWEAR', 'FOOTWEAR', 'ACCESSORY')),
    ADD CONSTRAINT ck_clothing_items__clothing_type CHECK (clothing_type IS NULL
        OR (category = 'TOP' AND clothing_type IN (
            'CASUAL_TEE', 'CROP_TOP', 'FITTED_TOP', 'SHORT_KURTI', 'LONG_KURTI', 'KURTA', 'OTHER_TOP'))
        OR (category = 'OUTERWEAR' AND clothing_type IN (
            'JACKET', 'BLAZER', 'PULLOVER', 'SWEATER_HOODIE', 'COAT'))
        OR (category = 'ACCESSORY' AND clothing_type IN (
            'EARRINGS', 'BRACELET', 'RING', 'NECKLACE', 'OTHER_JEWELLERY', 'BAG', 'SCARF', 'CAP', 'GLOVES',
            'OTHER_ACCESSORY')));
