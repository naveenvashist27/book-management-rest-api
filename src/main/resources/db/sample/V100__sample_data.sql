-- Sample data, loaded only in the dev profile.
INSERT INTO authors (name, bio) VALUES ('Joshua Bloch', 'Software engineer and author of Effective Java.');
INSERT INTO authors (name, bio) VALUES ('Robert C. Martin', 'Software engineer known as Uncle Bob.');
INSERT INTO authors (name, bio) VALUES ('Frank Herbert', 'American science fiction author.');

INSERT INTO books (title, isbn, genre, published_year, author_id)
SELECT 'Effective Java', '9780134685991', 'Programming', 2018, id FROM authors WHERE name = 'Joshua Bloch';
INSERT INTO books (title, isbn, genre, published_year, author_id)
SELECT 'Java Puzzlers', '9780321336781', 'Programming', 2005, id FROM authors WHERE name = 'Joshua Bloch';
INSERT INTO books (title, isbn, genre, published_year, author_id)
SELECT 'Clean Code', '9780132350884', 'Programming', 2008, id FROM authors WHERE name = 'Robert C. Martin';
INSERT INTO books (title, isbn, genre, published_year, author_id)
SELECT 'Dune', '9780441172719', 'Science Fiction', 1965, id FROM authors WHERE name = 'Frank Herbert';
