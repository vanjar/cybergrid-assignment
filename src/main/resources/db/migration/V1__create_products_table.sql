CREATE TABLE products (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    price DECIMAL(19, 2) NOT NULL
);

-- Optional: Insert some initial data
INSERT INTO products (name, description, price) VALUES
    ('Laptop', 'High-performance laptop with 16GB RAM', 999.99),
    ('Smartphone', 'Latest model with 5G capabilities', 699.99),
    ('Headphones', 'Noise-cancelling wireless headphones', 199.99);