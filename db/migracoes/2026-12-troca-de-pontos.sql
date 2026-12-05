-- =====================================================================
-- Migração: troca de pontos (dezembro/2026)
--
-- Atualiza um banco kl_club criado antes da tabela recompensa, SEM apagar os
-- dados (o script.sql começa com DROP DATABASE e não serve para isso).
-- Pode rodar mais de uma vez: cada passo só acontece se ainda faltar.
-- Banco novo, criado pelo script.sql, já está atualizado e não precisa dela.
-- =====================================================================

USE kl_club;

CREATE TABLE IF NOT EXISTS recompensa (
    id_recompensa INT PRIMARY KEY AUTO_INCREMENT,
    fk_produto INT NOT NULL UNIQUE,
    pontos_necessarios INT NOT NULL,
    ativo TINYINT NOT NULL,
    CONSTRAINT fk_recompensa_produto
        FOREIGN KEY (fk_produto) REFERENCES produto (id_produto)
);

-- pedido.pontos_gastos
SET @falta = (SELECT COUNT(*) = 0 FROM information_schema.columns
              WHERE table_schema = DATABASE() AND table_name = 'pedido' AND column_name = 'pontos_gastos');
SET @sql = IF(@falta,
    'ALTER TABLE pedido ADD COLUMN pontos_gastos INT NOT NULL DEFAULT 0 AFTER pontos_gerados',
    'DO 0');
PREPARE passo FROM @sql;
EXECUTE passo;
DEALLOCATE PREPARE passo;

-- item_pedido.fk_recompensa, eh_recompensa e a chave estrangeira
SET @falta = (SELECT COUNT(*) = 0 FROM information_schema.columns
              WHERE table_schema = DATABASE() AND table_name = 'item_pedido' AND column_name = 'fk_recompensa');
SET @sql = IF(@falta,
    'ALTER TABLE item_pedido
        ADD COLUMN fk_recompensa INT NULL,
        ADD COLUMN eh_recompensa TINYINT GENERATED ALWAYS AS (fk_recompensa IS NOT NULL) STORED,
        ADD CONSTRAINT fk_item_pedido_recompensa
            FOREIGN KEY (fk_recompensa) REFERENCES recompensa (id_recompensa)',
    'DO 0');
PREPARE passo FROM @sql;
EXECUTE passo;
DEALLOCATE PREPARE passo;

-- uq_item_pedido_produto passa a incluir eh_recompensa. A troca é feita num único ALTER
-- porque a chave estrangeira de fk_pedido precisa de um índice o tempo todo.
SET @falta = (SELECT COUNT(*) = 0 FROM information_schema.statistics
              WHERE table_schema = DATABASE() AND table_name = 'item_pedido'
                AND index_name = 'uq_item_pedido_produto' AND column_name = 'eh_recompensa');
SET @sql = IF(@falta,
    'ALTER TABLE item_pedido
        ADD UNIQUE KEY uq_item_pedido_produto_novo (fk_pedido, fk_produto, eh_recompensa),
        DROP INDEX uq_item_pedido_produto',
    'DO 0');
PREPARE passo FROM @sql;
EXECUTE passo;
DEALLOCATE PREPARE passo;

SET @renomear = (SELECT COUNT(*) > 0 FROM information_schema.statistics
                 WHERE table_schema = DATABASE() AND table_name = 'item_pedido'
                   AND index_name = 'uq_item_pedido_produto_novo');
SET @sql = IF(@renomear,
    'ALTER TABLE item_pedido RENAME INDEX uq_item_pedido_produto_novo TO uq_item_pedido_produto',
    'DO 0');
PREPARE passo FROM @sql;
EXECUTE passo;
DEALLOCATE PREPARE passo;
