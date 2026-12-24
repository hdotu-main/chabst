package com.dongd.crm.controller;


import com.dongd.common.util.Result;
import com.dongd.crm.service.IFollowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 关注表 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "关注表")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/follow")
public class FollowController {

    private final IFollowService followService;

    @PreAuthorize("hasRole('USER')")
    @PostMapping
    @Operation(summary = "关注")
    public Result<Void> follow(@NotNull Long followId) {
        return followService.follow(followId);
    }
}
