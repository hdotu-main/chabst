package com.dongd.pms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dongd.pms.pojo.entity.Product;
import com.dongd.pms.pojo.vo.ProductVo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 商品 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2026-01-01
 */
public interface ProductMapper extends BaseMapper<Product> {

    ProductVo getDetailById(Long id);

    /**
     * 按商品封面图片向量查询相似商品ID（分页，支持排序）
     * <p>
     * 仅保留余弦距离不超过 maxDistance 的商品，避免返回无关商品。
     * </p>
     */
    @Select("<script>" +
            "SELECT p.id FROM product p " +
            "WHERE p.status = 1 AND p.embedding IS NOT NULL " +
            "AND p.embedding &lt;=&gt; #{embedding}::vector &lt;= #{maxDistance} " +
            "ORDER BY " +
            "p.embedding &lt;=&gt; #{embedding}::vector ASC, " +
            "CASE WHEN #{sort} = 0 THEN p.sale_count END DESC, " +
            "CASE WHEN #{sort} = 1 THEN p.price END DESC, " +
            "CASE WHEN #{sort} = 2 THEN p.price END ASC, " +
            "p.id ASC " +
            "OFFSET #{offset} LIMIT #{limit}" +
            "</script>")
    List<Long> selectSimilarProductIdsByPage(@Param("embedding") String embedding,
                                             @Param("maxDistance") double maxDistance,
                                             @Param("offset") long offset,
                                             @Param("limit") int limit,
                                             @Param("sort") int sort);

    /**
     * 统计与图片相似的商品数量
     */
    @Select("<script>" +
            "SELECT COUNT(*) FROM product p " +
            "WHERE p.status = 1 AND p.embedding IS NOT NULL " +
            "AND p.embedding &lt;=&gt; #{embedding}::vector &lt;= #{maxDistance}" +
            "</script>")
    Long countSimilarProducts(@Param("embedding") String embedding,
                              @Param("maxDistance") double maxDistance);
}
