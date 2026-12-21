CREATE TABLE foto_ejemplar (
    ejemplar_id BIGINT PRIMARY KEY REFERENCES ejemplar(id),
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('image/jpeg', 'image/png')),
    contenido BYTEA NOT NULL
);
