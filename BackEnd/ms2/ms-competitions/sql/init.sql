-- A executer une fois dans MySQL Workbench si necessaire.
CREATE DATABASE IF NOT EXISTS competitions_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE competitions_db;
-- Hibernate cree/actualise les trois tables au demarrage.
