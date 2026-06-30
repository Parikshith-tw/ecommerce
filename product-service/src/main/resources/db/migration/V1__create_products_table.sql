CREATE TABLE products (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    price DOUBLE PRECISION NOT NULL,
    category VARCHAR(255) NOT NULL,
    inventory_count INT NOT NULL
);

INSERT INTO products (name, price, category, inventory_count) VALUES ('iPhone 15', 799.99, 'Electronics', 10);
INSERT INTO products (name, price, category, inventory_count) VALUES ('Sony Headphones', 349.99, 'Audio', 0);
INSERT INTO products (name, price, category, inventory_count) VALUES ('Mechanical Keyboard', 120.00, 'Electronics', 5);
INSERT INTO products (name, price, category, inventory_count) VALUES ('Coffee Maker', 89.99, 'Appliances', 3);
