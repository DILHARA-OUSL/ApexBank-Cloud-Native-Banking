package com.apexbank.notification.controller;
import java.util.*;
import com.apexbank.notification.model.Notification;
import com.apexbank.notification.service.NotificationService;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/notifications")
public class NotificationController {
 private final NotificationService service;
 public NotificationController(NotificationService service){this.service=service;}
 @GetMapping("/me") public List<Notification> history(JwtAuthenticationToken token){return service.history(UUID.fromString(token.getToken().getSubject()));}
 @GetMapping("/admin/list") public List<Notification> all(){return service.all();}
}
