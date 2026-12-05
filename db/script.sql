-- =====================================================================

DROP DATABASE IF EXISTS kl_club;
CREATE DATABASE IF NOT EXISTS kl_club;
USE kl_club;

-- ---------------------------------------------------------------------
-- Catálogo
-- ---------------------------------------------------------------------

CREATE TABLE categoria (
    id_categoria INT PRIMARY KEY AUTO_INCREMENT,
    nome VARCHAR(100) NOT NULL UNIQUE,
    ativo TINYINT NOT NULL
);

CREATE TABLE produto (
    id_produto INT PRIMARY KEY AUTO_INCREMENT,
    fk_categoria INT NOT NULL,
    nome VARCHAR(100) NOT NULL,
    descricao TEXT NULL,
    ingredientes TEXT NULL,
    preco DECIMAL(10,2) NOT NULL,
    pontuacao INT NOT NULL,
    imagem VARCHAR(500) NULL,
    disponibilidade TINYINT(1) NOT NULL,
    CONSTRAINT fk_produto_categoria
        FOREIGN KEY (fk_categoria) REFERENCES categoria (id_categoria)
);

-- ---------------------------------------------------------------------
-- Cliente (cadastro opcional — tela própria, com opção de pular)
-- ---------------------------------------------------------------------

CREATE TABLE usuario (
    id_usuario INT PRIMARY KEY AUTO_INCREMENT,
    nome VARCHAR(100) NOT NULL,
    cpf CHAR(11) NOT NULL UNIQUE,
    telefone VARCHAR(20) NOT NULL UNIQUE,
    conta_criada DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- Recompensa (troca de pontos): um produto que o cliente leva de graça
-- gastando pontos. Cada produto tem no máximo uma recompensa.
-- ---------------------------------------------------------------------

CREATE TABLE recompensa (
    id_recompensa INT PRIMARY KEY AUTO_INCREMENT,
    fk_produto INT NOT NULL UNIQUE,
    pontos_necessarios INT NOT NULL,
    ativo TINYINT NOT NULL,
    CONSTRAINT fk_recompensa_produto
        FOREIGN KEY (fk_produto) REFERENCES produto (id_produto)
);

-- ---------------------------------------------------------------------
-- Combo: pacote de produtos com preço e pontos próprios, definidos pelo admin
-- ---------------------------------------------------------------------

CREATE TABLE combo (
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

CREATE TABLE combo_produto (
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

-- ---------------------------------------------------------------------
-- Pedido (cliente é opcional — pedido pode ser feito sem cadastro)
-- ---------------------------------------------------------------------

CREATE TABLE pedido (
    id_pedido INT PRIMARY KEY AUTO_INCREMENT,
    data_hora DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modalidade ENUM('LOCAL', 'RETIRADA') NOT NULL,
    status_pedido ENUM('PENDENTE', 'PAGO', 'EM_PREPARO', 'PRONTO_PARA_RETIRADA', 'CONCLUIDO', 'CANCELADO') NOT NULL,
    forma_pagamento ENUM('PIX', 'CREDITO', 'DEBITO', 'VOUCHER', 'DINHEIRO') NOT NULL,
    valor_total DECIMAL(10,2)  NOT NULL,
    pontos_gerados INT NOT NULL,
    -- Pontos gastos em recompensas (o saldo do cliente é ganhos - gastos)
    pontos_gastos INT NOT NULL DEFAULT 0,
    observacoes VARCHAR(500) NULL,
    fk_usuario INT NULL,
    CONSTRAINT fk_pedido_usuario
        FOREIGN KEY (fk_usuario) REFERENCES usuario (id_usuario),
    -- Dashboard, gestão e histórico filtram por data
    INDEX idx_pedido_data_hora (data_hora)
);

CREATE TABLE item_pedido (
    id_item_pedido INT PRIMARY KEY AUTO_INCREMENT,
    fk_pedido INT NOT NULL,
    fk_produto INT NOT NULL,
    quantidade INT NOT NULL,
    preco_unitario DECIMAL(10,2) NOT NULL,
    pontos_unitario INT NOT NULL,
    -- Preenchido só nos itens trocados por pontos (preco_unitario e pontos_unitario = 0)
    fk_recompensa INT NULL,
    -- 1 nos itens de recompensa: deixa o mesmo produto entrar pago e como recompensa
    eh_recompensa TINYINT GENERATED ALWAYS AS (fk_recompensa IS NOT NULL) STORED,
    CONSTRAINT fk_item_pedido_pedido
        FOREIGN KEY (fk_pedido) REFERENCES pedido (id_pedido),
    CONSTRAINT fk_item_pedido_produto
        FOREIGN KEY (fk_produto) REFERENCES produto (id_produto),
    CONSTRAINT fk_item_pedido_recompensa
        FOREIGN KEY (fk_recompensa) REFERENCES recompensa (id_recompensa),
    -- Cada produto aparece no máximo uma vez por pedido como item pago e uma como recompensa
    CONSTRAINT uq_item_pedido_produto UNIQUE (fk_pedido, fk_produto, eh_recompensa)
);

-- ---------------------------------------------------------------------
-- Combos vendidos em um pedido
-- ---------------------------------------------------------------------

CREATE TABLE pedido_combo (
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
CREATE TABLE pedido_combo_produto (
    id_pedido_combo_produto INT PRIMARY KEY AUTO_INCREMENT,
    fk_pedido_combo INT NOT NULL,
    fk_produto INT NOT NULL,
    quantidade INT NOT NULL,
    CONSTRAINT fk_pedido_combo_produto_combo
        FOREIGN KEY (fk_pedido_combo) REFERENCES pedido_combo (id_pedido_combo),
    CONSTRAINT fk_pedido_combo_produto_produto
        FOREIGN KEY (fk_produto) REFERENCES produto (id_produto)
);

-- ---------------------------------------------------------------------
-- Acesso da dashboard
-- ---------------------------------------------------------------------

CREATE TABLE funcionario (
    id_funcionario INT PRIMARY KEY AUTO_INCREMENT,
    nome VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    senha VARCHAR(255) NOT NULL,
    ativo TINYINT NOT NULL,
    nivel ENUM('ADMINISTRADOR', 'OPERACIONAL') NOT NULL
);