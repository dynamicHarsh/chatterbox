ALTER TABLE messages ADD COLUMN search_vector tsvector;

CREATE INDEX idx_messages_search ON messages USING GIN (search_vector);

UPDATE messages SET search_vector = to_tsvector('english', content);

CREATE OR REPLACE FUNCTION messages_search_vector_update() RETURNS trigger AS $$
BEGIN
    NEW.search_vector := to_tsvector('english', NEW.content);
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_messages_search_vector
    BEFORE INSERT OR UPDATE OF content ON messages
    FOR EACH ROW
    EXECUTE FUNCTION messages_search_vector_update();
