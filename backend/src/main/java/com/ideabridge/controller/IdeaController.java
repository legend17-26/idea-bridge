package com.ideabridge.controller;

import com.ideabridge.dto.CreateIdeaRequest;
import com.ideabridge.dto.IdeaResponse;
import com.ideabridge.dto.PagedIdeaResponse;
import com.ideabridge.dto.UpdateIdeaRequest;
import com.ideabridge.service.IdeaService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ideas")
public class IdeaController {

    private final IdeaService ideaService;

    public IdeaController(IdeaService ideaService) {
        this.ideaService = ideaService;
    }

    @GetMapping
    public ResponseEntity<PagedIdeaResponse> getPublicIdeas(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "9") int size
    ) {
        return ResponseEntity.ok(ideaService.getPublicIdeas(category, search, page, size));
    }

    @GetMapping("/my")
    public ResponseEntity<List<IdeaResponse>> getMyIdeas(Authentication authentication) {
        return ResponseEntity.ok(ideaService.getMyIdeas(authentication.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<IdeaResponse> getPublicIdeaById(@PathVariable Long id) {
        return ResponseEntity.ok(ideaService.getPublicIdeaById(id));
    }

    @PostMapping
    public ResponseEntity<IdeaResponse> createIdea(
            @Valid @RequestBody CreateIdeaRequest request,
            Authentication authentication
    ) {
        IdeaResponse created = ideaService.createIdea(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<IdeaResponse> updateIdea(
            @PathVariable Long id,
            @Valid @RequestBody UpdateIdeaRequest request,
            Authentication authentication
    ) {
        IdeaResponse updated = ideaService.updateIdea(id, request, authentication.getName());
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteIdea(
            @PathVariable Long id,
            Authentication authentication
    ) {
        ideaService.deleteIdea(id, authentication.getName());
        return ResponseEntity.ok(Map.of("message", "Idea deleted successfully."));
    }
}
