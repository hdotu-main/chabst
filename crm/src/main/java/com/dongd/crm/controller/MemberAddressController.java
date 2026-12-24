package com.dongd.crm.controller;


import cn.hutool.core.bean.BeanUtil;
import com.dongd.common.pojo.dto.crm.MemberAddressDto;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.crm.pojo.entity.MemberAddress;
import com.dongd.crm.service.IMemberAddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 会员地址表 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2026-01-18
 */
@Validated
@Tag(name = "会员地址表")
@RestController
@RequiredArgsConstructor
@RequestMapping("/user-address")
public class MemberAddressController {

    private final IMemberAddressService userAddressService;

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/list-by-user-id")
    @Operation(summary = "根据用户ID查询会员地址")
    public Result<List<MemberAddressDto>> listByUserId(Long userId) {
        List<MemberAddress> addresses = userAddressService.listByUserId(userId);
        return Result.success(addresses.stream().map(address -> {
            MemberAddressDto dto = BeanUtil.copyProperties(address, MemberAddressDto.class);
            dto.setUserId(address.getMemberId());
            dto.setUserName(address.getMemberName());
            return dto;
        }).toList());
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/get-by-id")
    @Operation(summary = "根据ID查询会员地址")
    public Result<MemberAddressDto> getById(Long id) {
        MemberAddress address = userAddressService.getById(id);
        if (address == null || !address.getMemberId().equals(UserHolder.getUserId())) {
            return Result.error("地址不存在或无权访问");
        }
        MemberAddressDto dto = BeanUtil.copyProperties(address, MemberAddressDto.class);
        dto.setUserId(address.getMemberId());
        dto.setUserName(address.getMemberName());
        return Result.success(dto);
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/add")
    @Operation(summary = "添加会员地址")
    public Result<Void> add(@RequestBody @Validated(Insert.class) @NotNull(message = "用户地址信息不能为空") MemberAddressDto memberAddressDto) {
        return userAddressService.add(memberAddressDto);
    }

    @PreAuthorize("hasRole('USER')")
    @PutMapping("/update")
    @Operation(summary = "更新会员地址")
    public Result<Void> update(@RequestBody @Validated(Update.class) @NotNull(message = "用户地址信息不能为空") MemberAddressDto memberAddressDto) {
        return userAddressService.modify(memberAddressDto);
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除会员地址")
    public Result<Void> delete(@PathVariable Long id) {
        boolean removed = userAddressService.lambdaUpdate()
                .eq(MemberAddress::getId, id)
                .eq(MemberAddress::getMemberId, UserHolder.getUserId())
                .remove();
        return removed ? Result.success() : Result.error("地址不存在或无权操作");
    }
}
