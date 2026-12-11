package com.example.sdeam.controller;
import com.example.sdeam.dto.*;
import com.example.sdeam.entity.Friendship;
import com.example.sdeam.service.FriendService;
import com.example.sdeam.security.SecurityUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/friend")
public class FriendController {
    private final FriendService friends;
    public FriendController(FriendService friends) { this.friends=friends; }
    @PostMapping("/request") @ResponseStatus(HttpStatus.CREATED) public Friendship request(@RequestBody UserRequests.Friend req) { return friends.request(SecurityUtils.getCurrentUserId(),req.receiverId()); }
    @GetMapping("/requests") public PageDTO<FriendRequestDTO> requests(@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int pageSize) { return friends.requests(SecurityUtils.getCurrentUserId(),page,pageSize); }
    @PostMapping("/accept") @ResponseStatus(HttpStatus.NO_CONTENT) public void accept(@RequestBody UserRequests.Request req) { friends.handle(SecurityUtils.getCurrentUserId(),req.friendshipId(),true); }
    @PostMapping("/reject") @ResponseStatus(HttpStatus.NO_CONTENT) public void reject(@RequestBody UserRequests.Request req) { friends.handle(SecurityUtils.getCurrentUserId(),req.friendshipId(),false); }
    @GetMapping("/list") public PageDTO<PublicUserDTO> list(@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int pageSize) { return friends.list(SecurityUtils.getCurrentUserId(),page,pageSize); }
    @DeleteMapping("/{friendId}") @ResponseStatus(HttpStatus.NO_CONTENT) public void remove(@PathVariable Integer friendId) { friends.remove(SecurityUtils.getCurrentUserId(),friendId); }
}
