package com.library.model;

import com.library.util.Validation;

import java.util.Objects;

/**
 * Bibliographic information about a title. A {@code Book} is the abstract work (identified by ISBN);
 * the physical objects that can be borrowed are {@link BookCopy} instances.
 */
public class Book {
    private final String isbn;
    private String title;
    private String author;
    private int publicationYear;
    private String genre;

    private Book(Builder b) {
        this.isbn = Validation.normalizeIsbn(b.isbn);
        this.title = Validation.requireText(b.title, "title");
        this.author = Validation.requireText(b.author, "author");
        this.publicationYear = Validation.requireYear(b.publicationYear);
        this.genre = b.genre == null || b.genre.isBlank() ? "General" : b.genre.trim();
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public int getPublicationYear() {
        return publicationYear;
    }

    public String getGenre() {
        return genre;
    }

    public void setTitle(String title) {
        this.title = Validation.requireText(title, "title");
    }

    public void setAuthor(String author) {
        this.author = Validation.requireText(author, "author");
    }

    public void setPublicationYear(int year) {
        this.publicationYear = Validation.requireYear(year);
    }

    public void setGenre(String genre) {
        this.genre = Validation.requireText(genre, "genre");
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Book other && isbn.equals(other.isbn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(isbn);
    }

    @Override
    public String toString() {
        return "\"" + title + "\" by " + author + " (" + publicationYear + ", " + genre + ", ISBN " + isbn + ")";
    }

    /** Builder pattern: keeps construction readable and validation in one place. */
    public static final class Builder {
        private String isbn;
        private String title;
        private String author;
        private int publicationYear;
        private String genre;

        private Builder() {
        }

        public Builder isbn(String isbn) {
            this.isbn = isbn;
            return this;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder author(String author) {
            this.author = author;
            return this;
        }

        public Builder publicationYear(int year) {
            this.publicationYear = year;
            return this;
        }

        public Builder genre(String genre) {
            this.genre = genre;
            return this;
        }

        public Book build() {
            return new Book(this);
        }
    }
}
