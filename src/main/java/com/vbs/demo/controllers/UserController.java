package com.vbs.demo.controllers;

import jakarta.servlet.http.HttpSession;
import com.vbs.demo.dto.DisplayDto;
import com.vbs.demo.dto.LoginDto;
import com.vbs.demo.dto.UpdateDto;
import com.vbs.demo.models.History;
import com.vbs.demo.models.Transactions;
import com.vbs.demo.models.User;
import com.vbs.demo.repositories.HistoryRepo;
import com.vbs.demo.repositories.TransactionRepo;
import com.vbs.demo.repositories.UserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import javax.swing.*;
import java.util.List;

@RestController
@CrossOrigin(origins = "*")
public class UserController {
    @Autowired
    UserRepo userRepo;
    @Autowired
    HistoryRepo historyRepo;
    @Autowired
    TransactionRepo transactionRepo;

    @PostMapping("/register")
    public String register(@RequestBody User user) {
        user.setRole("customer");
        userRepo.save(user);
        return "Successfully Registered";
    }
    @PostMapping("/login")
    public String login(@RequestBody LoginDto u, HttpSession session) {
        User user = userRepo.findByUsername(u.getUsername());
        if (user == null) {
            return "User not found";
        }
        if (!u.getPassword().equals(user.getPassword())) {
            return "Password Incorrect";
        }
        if (!u.getRole().equals(user.getRole())) {
            return "Role Incorrect";
        }
        session.setAttribute("userId", user.getId());
        session.setAttribute("role", user.getRole());

        return String.valueOf(user.getId());
    }

    @GetMapping("/get-details/{id}")
    public DisplayDto display(@PathVariable int id, HttpSession session) {
        if (session.getAttribute("userId") == null ||
                (!"admin".equalsIgnoreCase((String) session.getAttribute("role")) &&
                        !session.getAttribute("userId").equals(id))) {
            throw new RuntimeException("Unauthorized access");
        }
        User user = userRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        DisplayDto displayDto = new DisplayDto();
        displayDto.setUsername(user.getUsername());
        displayDto.setBalance(user.getBalance());
        displayDto.setFrozen(user.isFrozen());
        return displayDto;
    }

    @PostMapping("/update")
    public String update(@RequestBody UpdateDto obj, HttpSession session) {
        if (session.getAttribute("userId") == null ||
                (!"admin".equalsIgnoreCase((String) session.getAttribute("role")) &&
                        !session.getAttribute("userId").equals(obj.getId()))) {
            throw new RuntimeException("Unauthorized access");
        }
        User user = userRepo.findById(obj.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (obj.getKey().equalsIgnoreCase("name")) {
            if (user.getName().equalsIgnoreCase(obj.getValue())) return "Name cannot be same";
            user.setName(obj.getValue());

        } else if (obj.getKey().equalsIgnoreCase("Password")) {
            if (user.getPassword().equals(obj.getValue())) return "Password cannot be same ";
            user.setPassword(obj.getValue());
        } else if (obj.getKey().equalsIgnoreCase("email")) {
            if (user.getEmail().equalsIgnoreCase((obj.getValue()))) return "Email cannot be same";
            User user2 = userRepo.findByEmail(obj.getValue());
            if (user2 != null) return "Email already exists";
            user.setEmail(obj.getValue());
        } else {

            return "Invalid key";
        }
        userRepo.save(user);
        return "Update Completed Successfully";

    }

    @PostMapping("/add/{adminId}")
    public String addUser(@RequestBody User user, @PathVariable int adminId, HttpSession session) {
        if (!"admin".equalsIgnoreCase(
                (String) session.getAttribute("role")) ||
                !Integer.valueOf(adminId).equals(session.getAttribute("userId"))) {
            throw new RuntimeException("Access Denied: Admin only");
        }
        String role = user.getRole() == null ? "" : user.getRole().trim();
        user.setRole(role);

        if ("admin".equalsIgnoreCase(role)) {
            user.setBalance(0);
        }
        History h1 = new History();
        h1.setDescription("Admin "+adminId+" created User "+user.getUsername());
        historyRepo.save(h1);
        userRepo.save(user);

        if ("customer".equalsIgnoreCase(user.getRole())) {
            Transactions t = new Transactions();
            t.setAmount(user.getBalance());
            t.setCurrBalance(user.getBalance());
            t.setDescription("Rs. " + user.getBalance() + " Deposited Successfully");
            t.setUserId(user.getId());
            transactionRepo.save(t);
        }
        return "User added Successfully";
    }

    @GetMapping("/users")
    public List<User> getAllUsers(@RequestParam String sortBy, @RequestParam String order, HttpSession session)
    {
        if (!"admin".equalsIgnoreCase(
                (String) session.getAttribute("role"))) {
            throw new RuntimeException("Access Denied: Admin only");
        }
        Sort sort;
        if(order.equalsIgnoreCase("desc"))
        {
            sort= Sort.by(sortBy).descending();
        }
    else
    {
        sort = Sort.by(sortBy).ascending();
    }
    return userRepo.findAllByRole("customer",sort);
    }

    @GetMapping("/users/{keyword}")
   public List<User> search(@PathVariable String keyword, HttpSession session)
    {
        if (!"admin".equalsIgnoreCase(
                (String) session.getAttribute("role"))) {
            throw new RuntimeException("Access Denied: Admin only");
        }
        return userRepo.findAllByUsernameContainingIgnoreCaseAndRole(keyword,"customer");
    }
    @DeleteMapping("delete-user/{userId}/admin/{adminId}")
    public String deleteUser(@PathVariable int userId, @PathVariable int adminId, HttpSession session)
    {
        if (!"admin".equalsIgnoreCase(
                (String) session.getAttribute("role")) ||
                !Integer.valueOf(adminId).equals(session.getAttribute("userId"))) {
            throw new RuntimeException("Access Denied: Admin only");
        }
        User user = userRepo.findById(userId)
                .orElseThrow(()->new RuntimeException("user not found"));
        if(user.getBalance()>0)
        {
            return "Please empty account to delete";
        }
        History h1 = new History();
        h1.setDescription("Admin "+adminId+" deleted User "+user.getUsername());
        historyRepo.save(h1);
        userRepo.delete(user);
        return "User deleted successfully";
    }
    @GetMapping("/histories")
    public List<History> givenHistory(HttpSession session)
    {
        if (!"admin".equalsIgnoreCase(
                (String) session.getAttribute("role"))) {
            throw new RuntimeException("Access Denied: Admin only");
        }

        return historyRepo.findAll();
    }
}

