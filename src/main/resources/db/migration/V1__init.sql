-- UTENTI
CREATE TABLE users (
                       id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                       username      VARCHAR(50)  NOT NULL UNIQUE,
                       email         VARCHAR(255) NOT NULL,
                       password_hash VARCHAR(255) NOT NULL,
                       created_at    TIMESTAMP    NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX ux_users_email ON users (lower(email));

-- BRANI
CREATE TABLE tracks (
                        id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                        user_id           BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        title             VARCHAR(255) NOT NULL,
                        artist_name       VARCHAR(255),
                        album_name        VARCHAR(255),
                        cover_path        VARCHAR(500),
                        audio_path        VARCHAR(500),
                        original_filename VARCHAR(255),
                        original_format   VARCHAR(10),
                        duration_seconds  INTEGER,
                        file_size_bytes   BIGINT,
                        status            VARCHAR(20)  NOT NULL DEFAULT 'PENDING'
                            CHECK (status IN ('PENDING', 'CONVERTING', 'READY', 'FAILED')),
                        created_at        TIMESTAMP    NOT NULL DEFAULT now()
);
CREATE INDEX ix_tracks_user ON tracks (user_id);

-- PLAYLIST
CREATE TABLE playlists (
                           id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                           user_id     BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                           name        VARCHAR(100) NOT NULL,
                           description VARCHAR(500),
                           cover_path  VARCHAR(500),
                           created_at  TIMESTAMP    NOT NULL DEFAULT now()
);
CREATE INDEX ix_playlists_user ON playlists (user_id);

-- BRANI NELLE PLAYLIST
CREATE TABLE playlist_tracks (
                                 playlist_id BIGINT    NOT NULL REFERENCES playlists(id) ON DELETE CASCADE,
                                 track_id    BIGINT    NOT NULL REFERENCES tracks(id)    ON DELETE CASCADE,
                                 position    INTEGER   NOT NULL DEFAULT 0,
                                 added_at    TIMESTAMP NOT NULL DEFAULT now(),
                                 PRIMARY KEY (playlist_id, track_id)
);