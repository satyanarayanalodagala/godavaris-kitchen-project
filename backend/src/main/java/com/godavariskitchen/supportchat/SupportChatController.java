package com.godavariskitchen.supportchat;

import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.supportchat.SupportChatDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/customer/support-chat")
@PreAuthorize("hasRole('CUSTOMER')")
public class SupportChatController {
    private final SupportChatService service;
    private final SupportChatRateLimiter limits;
    public SupportChatController(SupportChatService service, SupportChatRateLimiter limits) {
        this.service=service; this.limits=limits;
    }
    @GetMapping("/questions")
    public ResponseEntity<Reply> questions(@AuthenticationPrincipal CustomUserDetails user) {
        return response(service.welcome(customerId(user)));
    }
    @PostMapping("/message")
    public ResponseEntity<Reply> message(@AuthenticationPrincipal CustomUserDetails user, @Valid @RequestBody Ask request) {
        Long id=customerId(user);
        limits.check(id);
        return response(service.chat(id,request));
    }
    @PostMapping("/feedback")
    public ResponseEntity<Reply> feedback(@AuthenticationPrincipal CustomUserDetails user, @Valid @RequestBody Feedback request) {
        Long id=customerId(user);
        limits.check(id);
        return response(service.feedback(id,request));
    }
    @ExceptionHandler(org.springframework.dao.DataAccessException.class)
    public ResponseEntity<Reply> databaseUnavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).cacheControl(CacheControl.noStore())
            .body(new Reply("FALLBACK","Support data is temporarily unavailable. Please try again later or contact the restaurant through the Support Center.",null,null,java.util.List.of(),null,false,java.util.List.of()));
    }
    private static Long customerId(CustomUserDetails user) {
        if(user==null || user.getUser()==null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Please sign in.");
        return user.getUserId();
    }
    private static ResponseEntity<Reply> response(Reply reply) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(reply);
    }
}
