USE drivedesk_db;

CREATE TABLE IF NOT EXISTS documents (
    document_id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    category ENUM('PRAVILNICI', 'OBRASCI', 'ISPITI', 'KANDIDATI', 'FINANSIJE', 'OSTALO')
        NOT NULL DEFAULT 'OSTALO',
    visibility ENUM('ALL_INSTRUCTORS', 'ADMIN_ONLY')
        NOT NULL DEFAULT 'ALL_INSTRUCTORS',
    file_name VARCHAR(255) NOT NULL,
    mime_type VARCHAR(120) NOT NULL DEFAULT 'application/pdf',
    file_size BIGINT NOT NULL DEFAULT 0,
    file_extension VARCHAR(16) NOT NULL DEFAULT 'pdf',
    storage_path VARCHAR(500),
    file_data LONGBLOB,
    candidate_id INT NULL,
    uploaded_by_user_id INT NULL,
    uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_documents_candidate
        FOREIGN KEY (candidate_id)
            REFERENCES candidates(candidate_id)
            ON UPDATE CASCADE
            ON DELETE SET NULL,

    CONSTRAINT fk_documents_uploaded_by
        FOREIGN KEY (uploaded_by_user_id)
            REFERENCES users(user_id)
            ON UPDATE CASCADE
            ON DELETE SET NULL,

    INDEX idx_documents_category (category),
    INDEX idx_documents_visibility (visibility),
    INDEX idx_documents_uploaded_at (uploaded_at)
) ENGINE=InnoDB;

SET @cand_doc_notes_col = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'candidate_documents'
      AND COLUMN_NAME = 'notes'
);

SET @cand_doc_notes_sql = IF(
    @cand_doc_notes_col = 0,
    'ALTER TABLE candidate_documents ADD COLUMN notes VARCHAR(255) NULL',
    'SELECT 1'
);

PREPARE cand_doc_stmt FROM @cand_doc_notes_sql;
EXECUTE cand_doc_stmt;
DEALLOCATE PREPARE cand_doc_stmt;

INSERT INTO document_types (document_name)
VALUES
    ('Lična karta'),
    ('Ljekarsko uvjerenje'),
    ('Fotografije'),
    ('Ugovor o obuci'),
    ('Prijava za polaganje ispita'),
    ('Potvrda o završenoj obuci'),
    ('Saglasnost roditelja / staratelja'),
    ('Kopija postojeće vozačke dozvole')
ON DUPLICATE KEY UPDATE
    document_name = VALUES(document_name);

INSERT INTO documents (
    title,
    description,
    category,
    visibility,
    file_name,
    mime_type,
    file_size,
    file_extension,
    uploaded_by_user_id
)
SELECT
    seed.title,
    seed.description,
    seed.category,
    seed.visibility,
    seed.file_name,
    seed.mime_type,
    seed.file_size,
    seed.file_extension,
    u.user_id
FROM (
    SELECT 'Pravilnik o polaganju vozačkih ispita 2026' AS title,
           'Zvanični pravilnik o proceduri polaganja teorijskog i praktičnog dijela vozačkog ispita.' AS description,
           'PRAVILNICI' AS category,
           'ALL_INSTRUCTORS' AS visibility,
           'pravilnik_vozacki_ispiti_2026.pdf' AS file_name,
           'application/pdf' AS mime_type,
           248640 AS file_size,
           'pdf' AS file_extension
    UNION ALL
    SELECT 'Obrazac ljekarskog uvjerenja za kandidate',
           'Standardizovani obrazac za ocjenu zdravstvene sposobnosti kandidata za kategorije A, B, C i D.',
           'OBRASCI',
           'ALL_INSTRUCTORS',
           'obrazac_ljekarsko_uvjerenje.pdf',
           'application/pdf',
           132410,
           'pdf'
    UNION ALL
    SELECT 'Prijava za teorijski i praktični ispit',
           'Zvanična prijava kandidata za izlazak na teorijski test, prvu pomoć ili praktičnu vožnju.',
           'ISPITI',
           'ALL_INSTRUCTORS',
           'prijava_ispit_drivedesk.docx',
           'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
           74520,
           'docx'
    UNION ALL
    SELECT 'Ispitna ruta i kriteriji ocjenjivanja — B kategorija',
           'Pregled ispitnih trasa u Zenici i bodovni kriteriji za praktični dio ispita.',
           'ISPITI',
           'ALL_INSTRUCTORS',
           'kriteriji_ocjenjivanja_b.pdf',
           'application/pdf',
           318920,
           'pdf'
    UNION ALL
    SELECT 'Ugovor o obuci kandidata — šablon 2026',
           'Tipski ugovor između autoškole i kandidata o izvođenju teorijske i praktične nastave.',
           'KANDIDATI',
           'ALL_INSTRUCTORS',
           'ugovor_o_obuci_sablon.pdf',
           'application/pdf',
           195200,
           'pdf'
    UNION ALL
    SELECT 'Interni cjenovnik i obračun naknada 2026',
           'Povjerljivi finansijski cjenovnik obuke, ispitnih taksi i mjesečnih obračuna instruktora.',
           'FINANSIJE',
           'ADMIN_ONLY',
           'interni_cjenovnik_2026.xlsx',
           'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
           86400,
           'xlsx'
    UNION ALL
    SELECT 'Zapisnik o tehničkoj ispravnosti vozila',
           'Administrativni pregled registracija, servisa i polisa osiguranja voznog parka.',
           'OSTALO',
           'ADMIN_ONLY',
           'zapisnik_vozila_admin.pdf',
           'application/pdf',
           164800,
           'pdf'
) AS seed
LEFT JOIN users u ON u.username = 'admin'
WHERE NOT EXISTS (
    SELECT 1 FROM documents d WHERE d.title = seed.title
);
