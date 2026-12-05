package com.documind.controller;

import com.documind.dto.NameRequest;
import com.documind.dto.NamedItemResponse;
import com.documind.service.CatalogService;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/categories")
    public List<NamedItemResponse> getCategories() {
        return catalogService.getCategories();
    }

    @PostMapping("/categories")
    public ResponseEntity<NamedItemResponse> createCategory(@RequestBody NameRequest request) {
        NamedItemResponse created = catalogService.createCategory(request.name());
        return ResponseEntity.created(URI.create("/api/categories/" + created.id())).body(created);
    }

    @GetMapping("/tags")
    public List<NamedItemResponse> getTags() {
        return catalogService.getTags();
    }

    @PostMapping("/tags")
    public ResponseEntity<NamedItemResponse> createTag(@RequestBody NameRequest request) {
        NamedItemResponse created = catalogService.createTag(request.name());
        return ResponseEntity.created(URI.create("/api/tags/" + created.id())).body(created);
    }
}
