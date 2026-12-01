package com.bankflow.controller;
import com.bankflow.dto.*;import com.bankflow.repo.*;import com.bankflow.service.*;import com.bankflow.exception.ApiException;import org.springframework.web.bind.annotation.*;import org.springframework.http.*;import org.springframework.transaction.annotation.Transactional;import java.util.*;
@RestController @RequestMapping("/api/notifications") public class NotificationController {private final NotificationRepository repo;private final CurrentUser current;public NotificationController(NotificationRepository repo,CurrentUser current){this.repo=repo;this.current=current;}
@GetMapping public List<Views.NotificationView> list(){return repo.findByUserIdOrderByCreatedAtDesc(current.get().id).stream().map(Views.NotificationView::of).toList();}
@PatchMapping("/{id}/read") @Transactional public Views.NotificationView read(@PathVariable Long id){var n=repo.findByIdAndUserId(id,current.get().id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Notification not found"));n.isRead=true;return Views.NotificationView.of(n);}
}
