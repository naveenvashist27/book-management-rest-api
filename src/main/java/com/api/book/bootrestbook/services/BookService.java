package com.api.book.bootrestbook.services;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.api.book.bootrestbook.entites.Book;

@Component
public class BookService {

    private static List<Book> list = new ArrayList<>();

    static {
        list.add(new Book(12, "Java Complete Reference ", "XYZ"));
        list.add(new Book(36, "Head First to Java", "ABC"));
        list.add(new Book(12963, "Thing in Java", "LMN"));
    }

    public List<Book> getAllBooks() {
        return list;
    }

    public Book getBookById(int id) {
        return list.stream()
                .filter(e -> e.getId() == id)
                .findFirst()
                .orElse(null);
    }

    // Alternatively, if you want your Spring Boot API to handle missing items
    // cleanly, you can return an Optional<Book> directly from your service and let
    // the controller handle it:java// In your Service class
    // public Optional<Book> getBookById(int id) {
    // return list.stream()
    // .filter(e -> e.getId() == id)
    // .findFirst();
    // }

    // // adding the book
    // public void addBook(Book b) {
    // list.add(b);
    // }

    public Book addBook(Book b) {
        list.add(b);
        return b;
    }

    // public void deleteBook(int bid) {
    // list = list.stream().filter(book-> {
    // if (bid != book.getId()) {
    // return true;
    // }else{
    // return false;
    // }
    // }).collect(Collectors.toList());
    // }

    // // this above can be done in single line

    public void deleteBook(int bid) {
        list = list.stream().filter(book -> book.getId() != bid).collect(Collectors.toList());
    }
    // // we have just stored the new list which are not matching with the bid to
    // delete into a new list or same list depend on us

    // // update the book
    // public void updateBook(Book book , int bookId){
    //     list.stream().map(b->{
    //         if(b.getId()==bookId){
    //             b.setTitle(book.getTitle());
    //             b.setAuthor(book.getAuthor());
    //         }
    //         return  b;
    //     }).collect(Collectors.toList());
    // }

    public void updateBook(Book book, int bookId) {
    list.stream()
        .filter(b -> b.getId() == bookId)
        .findFirst()
        .ifPresent(b -> {
            b.setTitle(book.getTitle());
            b.setAuthor(book.getAuthor());
        });
}




}
