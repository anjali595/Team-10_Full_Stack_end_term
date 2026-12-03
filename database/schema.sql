-- Reference schema. Spring JPA creates/updates these tables automatically in the demo setup.
CREATE TABLE rooms (id BIGINT PRIMARY KEY AUTO_INCREMENT, invite_code VARCHAR(32) NOT NULL UNIQUE, name VARCHAR(255) NOT NULL, host_member_id BIGINT, created_at TIMESTAMP);
CREATE TABLE room_members (id BIGINT PRIMARY KEY AUTO_INCREMENT, room_id BIGINT NOT NULL, display_name VARCHAR(255) NOT NULL, role VARCHAR(20) NOT NULL, online BOOLEAN NOT NULL, joined_at TIMESTAMP, UNIQUE(room_id, display_name));
CREATE TABLE tracks (id BIGINT PRIMARY KEY AUTO_INCREMENT, title VARCHAR(255) NOT NULL, artist VARCHAR(255), audio_url VARCHAR(1000) NOT NULL, duration_seconds INT);
CREATE TABLE queue_items (id BIGINT PRIMARY KEY AUTO_INCREMENT, room_id BIGINT NOT NULL, track_id BIGINT NOT NULL, added_by_member_id BIGINT NOT NULL, position INT, played BOOLEAN NOT NULL, added_at TIMESTAMP);
CREATE TABLE playback_states (room_id BIGINT PRIMARY KEY, track_id BIGINT, status VARCHAR(20), position_seconds DOUBLE, updated_at TIMESTAMP, sequence_number BIGINT);
CREATE TABLE skip_votes (id BIGINT PRIMARY KEY AUTO_INCREMENT, room_id BIGINT, member_id BIGINT, track_id BIGINT, created_at TIMESTAMP, UNIQUE(room_id, member_id, track_id));
