CREATE TABLE IF NOT EXISTS other_project_reviews
(
    serial_id BIGSERIAL PRIMARY KEY,
    chat_id BIGINT NOT NULL REFERENCES chat_id_table(chat_id) ON DELETE CASCADE,
    review_text TEXT NOT NULL
);