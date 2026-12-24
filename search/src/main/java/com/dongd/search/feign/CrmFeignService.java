package com.dongd.search.feign;

import com.dongd.common.pojo.dto.crm.MemberBasicDto;
import com.dongd.common.pojo.dto.crm.StrategySearchDto;
import com.dongd.common.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient("crm")
public interface CrmFeignService {

    @GetMapping("/crm/strategy/list-all")
    @Operation(summary = "查询所有攻略")
    Result<List<StrategySearchDto>> listAll();

    @GetMapping("/crm/strategy/get-one/{id}")
    @Operation(summary = "查询单个攻略")
    Result<StrategySearchDto> getOne(@PathVariable Long id);

    @GetMapping("/crm/member/list-all")
    @Operation(summary = "获取所有会员列表")
    Result<List<MemberBasicDto>> listAllMembers();

    @GetMapping("/crm/member/get-one-by-id/{id}")
    @Operation(summary = "根据id获取会员")
    Result<MemberBasicDto> getOneById(@PathVariable Long id);
}
