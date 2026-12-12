package com.example.sdeam.controller;

import com.example.sdeam.dto.Trade.*;
import com.example.sdeam.dto.PageDTO;
import com.example.sdeam.mapper.TradeMapper;
import com.example.sdeam.service.TradeService;
import com.example.sdeam.security.SecurityUtils;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/trade")
public class TradeController {
    private final TradeService trade;
    private final TradeMapper db;

    public TradeController(TradeService trade, TradeMapper db) {
        this.trade=trade;
        this.db=db;
    }

    private int user() { return SecurityUtils.getCurrentUserId(); }

    @GetMapping("/cart")
    public Cart cart() {
        return trade.cart(user(),false);
    }

    @PostMapping("/cart/items")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void add(@RequestBody Selection selection) {
        trade.add(user(),selection);
    }

    @PutMapping("/cart/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void change(@PathVariable int id, @RequestBody Selection selection) {
        trade.change(user(),id,selection);
    }

    @DeleteMapping("/cart/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable int id) {
        trade.remove(user(),id);
    }

    @DeleteMapping("/cart")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear() {
        trade.remove(user(),null);
    }

    @GetMapping("/checkout")
    public Cart preview() {
        return trade.cart(user(),true);
    }

    @PostMapping("/orders")
    public Receipt create(@RequestBody Confirmation confirmation) {
        return trade.create(user(),confirmation);
    }

    @PostMapping("/orders/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable int id) {
        trade.cancel(user(),id);
    }

    @GetMapping("/orders")
    public PageDTO<Receipt> orders(@RequestParam(defaultValue="ALL") String filter, @RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="20") int pageSize) {
        return trade.orders(user(),filter,page,pageSize);
    }

    @GetMapping("/orders/{id}")
    public Receipt detail(@PathVariable int id) {
        return trade.detail(user(),id);
    }

    @PostMapping("/orders/{id}/pay")
    public Receipt pay(@PathVariable int id) {
        return trade.pay(user(),id);
    }

    @GetMapping("/library")
    public List<Holding> library() {
        return db.holdings(user(),null);
    }

    @GetMapping("/library/{id}")
    public Holding holding(@PathVariable int id) {
        return trade.holding(user(),id);
    }

    @PostMapping("/library/{id}/refund")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void refund(@PathVariable int id) {
        trade.refund(user(),id);
    }

    @GetMapping("/gifts")
    public List<Present> gifts() {
        return db.gifts(user());
    }

    @PostMapping("/gifts/{id}/accept")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void accept(@PathVariable int id) {
        trade.respond(user(),id,true);
    }

    @PostMapping("/gifts/{id}/decline")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decline(@PathVariable int id) {
        trade.respond(user(),id,false);
    }
}
