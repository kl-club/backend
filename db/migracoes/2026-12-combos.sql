-- =====================================================================
-- Migração: combos (dezembro/2026)
--
-- Atualiza um banco kl_club criado antes dos combos, SEM apagar os dados.
-- Pode rodar mais de uma vez. Não cria combos de exemplo (cadastre em POST /combos).
-- Banco que também não tem a troca de pontos: rode antes a 2026-12-troca-de-pontos.sql.
-- =====================================================================

USE kl_club;

CREATE TABLE IF NOT EXISTS combo (
    id_combo INT PRIMARY KEY AUTO_INCREMENT,
    fk_categoria INT NOT NULL,
    nome VARCHAR(100) NOT NULL UNIQUE,
    descricao TEXT NULL,
    imagem VARCHAR(500) NULL,
    preco DECIMAL(10,2) NOT NULL,
    pontuacao INT NOT NULL,
    ativo TINYINT NOT NULL,
    CONSTRAINT fk_combo_categoria
        FOREIGN KEY (fk_categoria) REFERENCES categoria (id_categoria)
);

CREATE TABLE IF NOT EXISTS combo_produto (
    id_combo_produto INT PRIMARY KEY AUTO_INCREMENT,
    fk_combo INT NOT NULL,
    fk_produto INT NOT NULL,
    quantidade INT NOT NULL,
    CONSTRAINT fk_combo_produto_combo
        FOREIGN KEY (fk_combo) REFERENCES combo (id_combo),
    CONSTRAINT fk_combo_produto_produto
        FOREIGN KEY (fk_produto) REFERENCES produto (id_produto),
    -- Cada produto aparece no máximo uma vez por combo, com a quantidade
    CONSTRAINT uq_combo_produto UNIQUE (fk_combo, fk_produto)
);

CREATE TABLE IF NOT EXISTS pedido_combo (
    id_pedido_combo INT PRIMARY KEY AUTO_INCREMENT,
    fk_pedido INT NOT NULL,
    fk_combo INT NOT NULL,
    -- Cópia do combo na hora da compra: mudanças posteriores não alteram o pedido
    nome VARCHAR(100) NOT NULL,
    quantidade INT NOT NULL,
    preco_unitario DECIMAL(10,2) NOT NULL,
    pontos_unitario INT NOT NULL,
    CONSTRAINT fk_pedido_combo_pedido
        FOREIGN KEY (fk_pedido) REFERENCES pedido (id_pedido),
    CONSTRAINT fk_pedido_combo_combo
        FOREIGN KEY (fk_combo) REFERENCES combo (id_combo),
    CONSTRAINT uq_pedido_combo UNIQUE (fk_pedido, fk_combo)
);

-- Composição do combo na hora da compra (quantidade por unidade do combo)
CREATE TABLE IF NOT EXISTS pedido_combo_produto (
    id_pedido_combo_produto INT PRIMARY KEY AUTO_INCREMENT,
    fk_pedido_combo INT NOT NULL,
    fk_produto INT NOT NULL,
    quantidade INT NOT NULL,
    CONSTRAINT fk_pedido_combo_produto_combo
        FOREIGN KEY (fk_pedido_combo) REFERENCES pedido_combo (id_pedido_combo),
    CONSTRAINT fk_pedido_combo_produto_produto
        FOREIGN KEY (fk_produto) REFERENCES produto (id_produto)
);
