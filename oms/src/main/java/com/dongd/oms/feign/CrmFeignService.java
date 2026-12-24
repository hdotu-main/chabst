package com.dongd.oms.feign;

import com.dongd.common.pojo.dto.crm.MemberAddressDto;
import com.dongd.common.pojo.dto.crm.MemberBasicDto;
import com.dongd.common.pojo.dto.crm.MemberDto;
import com.dongd.common.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;

@FeignClient("crm")
public interface CrmFeignService {

    @GetMapping("/crm/member/get-by-id/{id}")
    @Operation(summary = "根据id获取会员")
    Result<MemberDto> getById(@PathVariable Long id);

    @GetMapping("/crm/member/get-one-by-id/{id}")
    @Operation(summary = "根据id获取会员基础信息（单次查询，不含关注状态）")
    Result<MemberBasicDto> getBasicById(@PathVariable Long id);

    @PutMapping("/crm/member/update-points")
    @Operation(summary = "更新会员积分")
    Result<Void> updatePoints(@RequestParam Long id, @RequestParam BigDecimal points);

    @PutMapping("/crm/member/add-points")
    @Operation(summary = "增加会员积分")
    Result<Void> addPoints(@RequestParam Long id, @RequestParam BigDecimal points);

    @GetMapping("/crm/user-address/list-by-user-id")
    @Operation(summary = "根据用户ID查询会员地址")
    Result<List<MemberAddressDto>> listByUserId(@RequestParam Long userId);

    @GetMapping("/crm/user-address/get-by-id")
    @Operation(summary = "根据ID查询会员地址")
    Result<MemberAddressDto> getMemberAddressById(@RequestParam Long id);
}
