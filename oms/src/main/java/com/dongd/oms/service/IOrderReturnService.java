package com.dongd.oms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.oms.OrderReturnDto;
import com.dongd.common.util.Result;
import com.dongd.oms.pojo.entity.OrderReturn;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 订单退货 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IOrderReturnService extends IService<OrderReturn> {

    Result<Void> returnItem(OrderReturnDto orderReturnDto);

    List<OrderReturn> pageReturn(Long current, Integer status);

    List<OrderReturn> pageMyReturn(Long current, Integer status);

    Result<String> upload(MultipartFile file);

    Result<Void> removeFile(String url);

    /**
     * 审核通过退货并退款
     *
     * @param orderReturnId 退货记录ID
     * @return 操作结果
     */
    Result<Void> approveReturn(Long orderReturnId);

    /**
     * 拒绝退货申请
     *
     * @param orderReturnId 退货记录ID
     * @param rejectReason  拒绝原因
     * @return 操作结果
     */
    Result<Void> rejectReturn(Long orderReturnId, String rejectReason);
}
