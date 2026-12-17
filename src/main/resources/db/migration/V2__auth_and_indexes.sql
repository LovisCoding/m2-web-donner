ALTER TABLE person ADD COLUMN password_hash VARCHAR(255);
ALTER TABLE person ADD COLUMN role VARCHAR(50) DEFAULT 'USER' NOT NULL;

CREATE INDEX idx_listing_published_at ON listing(published_at);
CREATE INDEX idx_listing_area ON listing(area);
CREATE INDEX idx_listing_state ON listing(state);
CREATE INDEX idx_listing_owner ON listing(owner_id);
