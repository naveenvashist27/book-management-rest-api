package com.api.book.bootrestbook.controllers;

// import org.springframework.web.bind.annotation.RequestMapping;
// import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import com.api.book.bootrestbook.entites.Book;
import com.api.book.bootrestbook.services.BookService;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PutMapping;



@RestController
public class BookController {

    // @RequestMapping(value="/books", method=RequestMethod.GET)
    // in place of writing this request mapping we can write @GetMapping
    @Autowired
    private BookService bookService;
// // get all books
    @GetMapping("/books")
    public List<Book> getBooks() {
        return this.bookService.getAllBooks();
    }
// // get single book handler
    @GetMapping("/books/{id}")
    public Book getBook(@PathVariable("id") int id) {
        return bookService.getBookById(id);
    }

    // // m1 new book handler post means to create
    @PostMapping("/books")
    public Book addBook(@RequestBody Book book) {
        //TODO: process POST request
        System.out.println(book);
       return this.bookService.addBook(book);
        
    }

    // @PostMapping("/books")
    // public Book addBook(@RequestBody Book book) {
    //     //TODO: process POST request
    //    Book b = this.bookService.addBook(book);
    //    System.out.println(book);
    //     return b;
    // }
     // // without request body spring doesn't know should i create the Book object from JSON it may fail 
    // // With @RequestBody spring reads the json present in request body & convert it into a java book object 


    // // delete book handler 
    // // while deleteing you can have return type as void & also whatever you deleted both are allowed 
    @DeleteMapping("/books/{bookId}")
    public void deleteBook(@PathVariable("bookId") int bookId){
        this.bookService.deleteBook(bookId);
    }

    //update book handler 
    @PutMapping("books/{bookId}")
    public Book updateBook(@PathVariable("bookId") int bookId, @RequestBody Book book) {
        //TODO: process PUT request
        this.bookService.updateBook(book,bookId);
        return book;
    }

}