-- Средние цены торговой пары: одна запись на тик шедуллера.
CREATE TABLE price_record (
    id         BIGSERIAL PRIMARY KEY,
    symbol     VARCHAR(32)     NOT NULL,
    price      NUMERIC(38, 10) NOT NULL,
    fetched_at TIMESTAMPTZ     NOT NULL,
    -- Пара и момент до микросекунды уникальны: точный повтор отклонится.
    -- Две записи в одну секунду допустимы — их различают микросекунды.
    -- Индекс этого ограничения покрывает все запросы вида
    -- symbol = ? AND fetched_at BETWEEN ? AND ?, поэтому отдельный
    -- индекс по fetched_at не нужен.
    CONSTRAINT uq_price_record_symbol_fetched UNIQUE (symbol, fetched_at)
);
