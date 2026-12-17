package com.photographyweb.web.Login;

import org.springframework.web.bind.annotation.*;
import com.photographyweb.web.pojo.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;

import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/user")
public class LoginController {

    @Autowired
    private UserRepository userRepository;

    @PostMapping(value = "/submit", produces = "text/plain")
    public ResponseEntity<String> submitUser(@Valid @RequestBody User user) {
if (userRepository.existsByUsername(user.getUsername())) {
            return ResponseEntity.status(409)
                                 .body("Error: Username '" + user.getUsername() + "' already exists!");
        }

        userRepository.save(user);
        return ResponseEntity.ok("User details submitted successfully with ID: " + user.getId());
    }

    @GetMapping(value = "/{id}", produces = "application/json")
    public User getUserById(@PathVariable Long id) {
        return userRepository.findById(id).orElse(null);
    }

    @GetMapping(value = "/all", produces = "application/json")
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
}