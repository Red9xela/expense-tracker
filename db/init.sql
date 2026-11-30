CREATE TABLE IF NOT EXISTS categories (
    id   SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

-- Дополнительный функциональный индекс для регистронезависимой уникальности ("Еда" и "еда")
CREATE UNIQUE INDEX IF NOT EXISTS idx_categories_name_lower ON categories (LOWER(name));

CREATE TABLE IF NOT EXISTS transactions (
    id          SERIAL PRIMARY KEY,
    type        VARCHAR(10)    NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
    amount      NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    category_id INTEGER        NOT NULL REFERENCES categories (id),
    tx_date     DATE           NOT NULL,
    description TEXT
);

CREATE INDEX IF NOT EXISTS idx_transactions_tx_date ON transactions (tx_date);
CREATE INDEX IF NOT EXISTS idx_transactions_category_id ON transactions (category_id);

-- Тестовые данные для демонстрации
INSERT INTO categories (name) VALUES
    ('Зарплата'),
    ('Еда'),
    ('Транспорт'),
    ('Развлечения')
ON CONFLICT (name) DO NOTHING;

INSERT INTO transactions (type, amount, category_id, tx_date, description) VALUES
    ('INCOME',  85000.00, (SELECT id FROM categories WHERE name = 'Зарплата'),    '2026-11-05', 'Зарплата за октябрь'),
    ('INCOME',  15000.00, (SELECT id FROM categories WHERE name = 'Зарплата'),    '2026-11-20', 'Аванс'),
    ('EXPENSE',  1250.50, (SELECT id FROM categories WHERE name = 'Еда'),         '2026-11-06', 'Продукты в супермаркете'),
    ('EXPENSE',   420.00, (SELECT id FROM categories WHERE name = 'Еда'),         '2026-11-12', 'Обед в кафе'),
    ('EXPENSE',   350.00, (SELECT id FROM categories WHERE name = 'Транспорт'),   '2026-11-07', 'Проездной на метро'),
    ('EXPENSE',  2400.00, (SELECT id FROM categories WHERE name = 'Развлечения'), '2026-11-14', 'Билеты в кино и ужин'),
    ('EXPENSE',  3800.00, (SELECT id FROM categories WHERE name = 'Еда'),         '2026-11-22', 'Доставка продуктов');
