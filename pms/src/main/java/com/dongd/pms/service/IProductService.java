package com.dongd.pms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.pms.PhotoSearchQo;
import com.dongd.common.pojo.dto.pms.ProductDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.pms.pojo.entity.Product;
import com.dongd.pms.pojo.qo.ProductQo;
import com.dongd.pms.pojo.qo.ProductRecommendQo;
import com.dongd.pms.pojo.vo.ProductHistoryVo;
import com.dongd.pms.pojo.vo.ProductVo;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 商品 服务类
 * </p>
 *
 * @author Ascence
 * @since 2026-01-01
 */
public interface IProductService extends IService<Product> {

    void updateBatchForSms(List<com.dongd.common.pojo.dto.pms.ProductSmsDto> list);

    ProductVo getBasicById(Long id);

    PageResult<Product> pageItem(ProductQo productQo);

    PageResult<Product> recommend(ProductRecommendQo recommendQo);

    Result<Void> deleteBatchByIds(List<Long> ids);

    Result<Void> add(ProductDto productDto);

    Result<Void> modify(ProductDto productDto);

    ProductDto getDetailById(Long id);

    Result<String> upload(MultipartFile file);

    Result<Void> removeFile(String url);

    PageResult<Product> pageByPhoto(PhotoSearchQo photoSearchQo);

    int vectorizePhotos(boolean force);

    int vectorizeProductCovers(boolean force);

    List<Product> getSubjectProductByCategoryId(Long current, Long categoryId, Long subjectId);

    List<Product> pageByFlash(Long current, Long flashId, Long flashSessionId);

    List<ProductHistoryVo> pageHistory(LocalDateTime lastViewTime);

    void clearHistory();

    List<Product> pageFavorite(Long current);
}
