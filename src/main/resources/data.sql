-- 架空の社員データ。再起動しても同じ社員を重複登録しない。
INSERT INTO users (username) VALUES ('社員A'), ('社員B'), ('社員C')
ON CONFLICT (username) DO NOTHING;
