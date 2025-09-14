package com.example.demo.controller;

import com.example.demo.dto.ClientDto;
import com.example.demo.repo.ClientRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/clients")
@CrossOrigin(origins = "http://localhost:4200")
public class ClientController {

    private final ClientRepository repo;

    public ClientController(ClientRepository repo) {
        this.repo = repo;
    }

    // Create new client
    @PostMapping
    public ResponseEntity<?> createClient(@RequestBody ClientDto dto) {
        if (dto.name == null || dto.name.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Client name is required");
        }
        long id = repo.saveIfNotExists(dto);
        return ResponseEntity.ok().body(java.util.Map.of("id", id));
    }

    @GetMapping("/by-name")
    public List<ClientDto> getByName(@RequestParam("name") String name) {
        return repo.searchByName(name); // reuses LIKE-based search
    }
    // Search by partial name (autocomplete)
    @GetMapping("/search")
    public List<ClientDto> search(@RequestParam("q") String q) {
        return repo.searchByName(q);
    }

    // Fetch by id
//    @GetMapping("/{id}")
//    public ResponseEntity<ClientDto> getClient(@PathVariable("id") Long id) {
//        if (!repo.existsById(id)) {
//            return ResponseEntity.notFound().build();
//        }
//        return ResponseEntity.ok(repo.findById(id));
//    }
}