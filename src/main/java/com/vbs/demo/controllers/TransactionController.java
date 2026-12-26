package com.vbs.demo.controllers;
import com.vbs.demo.services.PdfStatementService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.io.IOException;

import com.vbs.demo.dto.TransactionDto;
import com.vbs.demo.dto.TransferDto;
import com.vbs.demo.models.Transactions;
import com.vbs.demo.models.User;
import com.vbs.demo.repositories.TransactionRepo;
import com.vbs.demo.repositories.UserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@CrossOrigin(origins = "*")

public class TransactionController {
    @Autowired
    UserRepo userRepo;
    @Autowired
    TransactionRepo transactionRepo;
    @Autowired
    PdfStatementService pdfStatementService;
    @PostMapping("/deposit")
    public String deposit(@RequestBody TransactionDto obj, HttpSession session)
    {
        if (session.getAttribute("userId") == null ||
                !"customer".equalsIgnoreCase((String) session.getAttribute("role")) ||
                !session.getAttribute("userId").equals(obj.getId())) {
            throw new RuntimeException("Unauthorized access");
        }
        if (obj.getAmount() <= 0) {
            return "Invalid deposit amount";
        }
        User user = userRepo.findById(obj.getId())
                .orElseThrow(()->new RuntimeException("User not found"));
        double newBalance = user.getBalance() + obj.getAmount();
        user.setBalance(newBalance);
        userRepo.save(user);

        Transactions t = new Transactions();
        t.setAmount(obj.getAmount());
        t.setCurrBalance(newBalance);
        t.setDescription("Rs " + obj.getAmount() + "  Deposited Successfully");
        t.setUserId(obj.getId());
        transactionRepo.save(t);
        return "Deposit Successful";
    }
    @PostMapping("/withdraw")
    public String withdraw(@RequestBody TransactionDto obj, HttpSession session)
    {
        if (session.getAttribute("userId") == null ||
                !"customer".equalsIgnoreCase((String) session.getAttribute("role")) ||
                !session.getAttribute("userId").equals(obj.getId())) {
            throw new RuntimeException("Unauthorized access");
        }
        if (obj.getAmount() <= 0) {
            return "Invalid withdrawal amount";
        }
        User user = userRepo.findById(obj.getId())
                .orElseThrow(()->new RuntimeException("User not found"));
        if (user.isFrozen()) {
            return "Account is frozen. Withdrawal not allowed.";
        }
        double newBalance = user.getBalance() - obj.getAmount();
        if(newBalance < 0)
        {
            return "Insufficient Balance";
        }
        user.setBalance(newBalance);
        userRepo.save(user);

        Transactions t = new Transactions();
        t.setAmount(obj.getAmount());
        t.setCurrBalance(newBalance);
        t.setDescription("Rs " + obj.getAmount()+ "  Withdrawal Successful");
        t.setUserId(obj.getId());
        transactionRepo.save(t);
        return "Withdrawal Successful";
    }
    @PostMapping("/transfer")
    public String transfer(@RequestBody TransferDto obj, HttpSession session) {
        if (session.getAttribute("userId") == null ||
                !"customer".equalsIgnoreCase((String) session.getAttribute("role")) ||
                !session.getAttribute("userId").equals(obj.getId())) {
            throw new RuntimeException("Unauthorized access");
        }
        User sender = userRepo.findById(obj.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (sender.isFrozen()) {
            return "Account is frozen. Transfer not allowed.";
        }
        User rec = userRepo.findByUsername(obj.getUsername());
        if (rec == null) return "Receiver not found";
        if (!"customer".equalsIgnoreCase(rec.getRole())) {
            return "Transfer to admin account is not allowed";
        }
        if (obj.getAmount() < 1) return "Invalid Amount";
        if (sender.getId() == rec.getId()) return "Self Transfer not allowed";

        double sbalance = sender.getBalance() - obj.getAmount();
        if (sbalance < 0) return "Insufficient Balance";
        sender.setBalance(sbalance);
        rec.setBalance(rec.getBalance() + obj.getAmount());
        userRepo.save(sender);
        userRepo.save(rec);

        Transactions t1 = new Transactions();
        Transactions t2 = new Transactions();

        t1.setAmount(obj.getAmount());
        t1.setCurrBalance(sbalance);
        t1.setDescription("Rs " + obj.getAmount() + " Sent to " + obj.getUsername());
        t1.setUserId(sender.getId());

        t2.setAmount(obj.getAmount());
        t2.setCurrBalance(rec.getBalance());
        t2.setDescription("Rs " + obj.getAmount() + " Received from " + sender.getUsername());
        t2.setUserId(rec.getId());
        transactionRepo.save(t1);
        transactionRepo.save(t2);
        return "Transfer Completed Successfully";
    }

    @GetMapping("/passbook/{id}")
    public List<Transactions> getPassbook(@PathVariable int id, HttpSession session)
    {
        if (session.getAttribute("userId") == null ||
                !session.getAttribute("userId").equals(id)) {
            throw new RuntimeException("Unauthorized access");
        }
        return transactionRepo.findAllByUserId(id);



        }
    @GetMapping("/statement/{id}")
    public ResponseEntity<byte[]> downloadStatement(@PathVariable int id, HttpSession session) throws IOException {
        if (session.getAttribute("userId") == null ||
                !session.getAttribute("userId").equals(id)) {
            throw new RuntimeException("Unauthorized access");
        }
        User user = userRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Transactions> transactions = transactionRepo.findAllByUserId(id);

        byte[] pdf = pdfStatementService.generateStatement(
                user.getUsername(), id, transactions);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=bank-statement-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/freeze/{id}")
    public String freezeAccount(@PathVariable int id, HttpSession session) {

        Object sessionUserId = session.getAttribute("userId");
        String role = (String) session.getAttribute("role");

        boolean isAdmin = "admin".equalsIgnoreCase(role);
        boolean isCustomer = "customer".equalsIgnoreCase(role);

        if (sessionUserId == null ||
                (!isAdmin && !(isCustomer && sessionUserId.equals(id)))) {
            throw new RuntimeException("Unauthorized access");
        }

        User user = userRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setFrozen(true);
        userRepo.save(user);

        return "Account frozen successfully";
    }
    @PostMapping("/unfreeze/{id}")
    public String unfreezeAccount(@PathVariable int id, HttpSession session) {
        if (!"admin".equalsIgnoreCase((String) session.getAttribute("role"))) {
            throw new RuntimeException("Access Denied: Admin only");
        }
        User user = userRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setFrozen(false);
        userRepo.save(user);

        return "Account unfrozen successfully";
    }
}
