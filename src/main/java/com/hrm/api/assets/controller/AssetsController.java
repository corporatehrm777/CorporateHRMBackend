package com.hrm.api.assets.controller;

import com.hrm.api.assets.dto.AssetDtos.AssetAssignmentDto;
import com.hrm.api.assets.dto.AssetDtos.AssetCategoryDto;
import com.hrm.api.assets.dto.AssetDtos.AssetDto;
import com.hrm.api.assets.dto.AssetDtos.AssignAssetRequest;
import com.hrm.api.assets.dto.AssetDtos.ReturnAssetRequest;
import com.hrm.api.assets.dto.AssetDtos.SaveAssetCategoryRequest;
import com.hrm.api.assets.dto.AssetDtos.SaveAssetRequest;
import com.hrm.api.assets.service.AssetService;
import com.hrm.api.shared.security.PermissionsCatalog.Assets;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.web.ResultResponseMapper;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assets")
public class AssetsController {

    private final AssetService assets;

    public AssetsController(AssetService assets) {
        this.assets = assets;
    }

    @GetMapping("/categories")
    @RequiresPermission(Assets.MANAGE)
    public List<AssetCategoryDto> getCategories() {
        return assets.getCategories();
    }

    @PostMapping("/categories")
    @RequiresPermission(Assets.MANAGE)
    public ResponseEntity<AssetCategoryDto> createCategory(@Valid @RequestBody SaveAssetCategoryRequest req) {
        return ResultResponseMapper.toCreated(assets.saveCategory(null, req), c -> "/api/v1/assets/categories/" + c.id());
    }

    @PutMapping("/categories/{id}")
    @RequiresPermission(Assets.MANAGE)
    public ResponseEntity<AssetCategoryDto> updateCategory(@PathVariable UUID id, @Valid @RequestBody SaveAssetCategoryRequest req) {
        return ResultResponseMapper.toResponse(assets.saveCategory(id, req));
    }

    @GetMapping("/items")
    @RequiresPermission(Assets.MANAGE)
    public List<AssetDto> getAssets() {
        return assets.getAssets();
    }

    @GetMapping("/mine")
    @RequiresPermission(Assets.READ_OWN)
    public List<AssetDto> getMyAssets() {
        return assets.getMyAssets();
    }

    @PostMapping("/items")
    @RequiresPermission(Assets.MANAGE)
    public ResponseEntity<AssetDto> createAsset(@Valid @RequestBody SaveAssetRequest req) {
        return ResultResponseMapper.toCreated(assets.createAsset(req), a -> "/api/v1/assets/items/" + a.id());
    }

    @PutMapping("/items/{id}")
    @RequiresPermission(Assets.MANAGE)
    public ResponseEntity<AssetDto> updateAsset(@PathVariable UUID id, @Valid @RequestBody SaveAssetRequest req) {
        return ResultResponseMapper.toResponse(assets.updateAsset(id, req));
    }

    @PostMapping("/items/{id}/assign")
    @RequiresPermission(Assets.MANAGE)
    public ResponseEntity<AssetDto> assign(@PathVariable UUID id, @Valid @RequestBody AssignAssetRequest req) {
        return ResultResponseMapper.toResponse(assets.assign(id, req));
    }

    @PostMapping("/items/{id}/return")
    @RequiresPermission(Assets.MANAGE)
    public ResponseEntity<AssetDto> returnAsset(@PathVariable UUID id, @Valid @RequestBody ReturnAssetRequest req) {
        return ResultResponseMapper.toResponse(assets.returnAsset(id, req));
    }

    @GetMapping("/items/{id}/assignments")
    @RequiresPermission(Assets.MANAGE)
    public ResponseEntity<List<AssetAssignmentDto>> getHistory(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(assets.getHistory(id));
    }
}
