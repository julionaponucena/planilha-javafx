CREATE TABLE lancamento (
    id        INTEGER PRIMARY KEY AUTOINCREMENT,
    data      TEXT,
    descricao TEXT NOT NULL DEFAULT '',
    valor     TEXT NOT NULL
);
