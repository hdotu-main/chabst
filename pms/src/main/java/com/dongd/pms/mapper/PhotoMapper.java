package com.dongd.pms.mapper;

import com.dongd.pms.pojo.entity.Photo;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 图片 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface PhotoMapper extends BaseMapper<Photo> {

    /**
     * 根据向量查询相似的商品ID列表
     *
     * @param embedding 向量数组
     * @param limit     返回数量限制
     * @return 商品ID列表
     */
    @Select("<script>" +
            "SELECT DISTINCT product_id FROM (" +
            "  SELECT p.product_id, p.embedding &lt;=&gt; #{embedding}::vector AS distance " +
            "  FROM photo p " +
            "  WHERE p.embedding IS NOT NULL " +
            "  ORDER BY distance " +
            "  LIMIT #{limit}" +
            ") AS tmp" +
            "</script>")
    List<Long> selectSimilarProductIds(@Param("embedding") String embedding, @Param("limit") int limit);

    /**
     * 根据向量查询相似的商品ID列表（按商品去重后分页，支持全局排序）
     * <p>
     * 仅保留相似度达到阈值（余弦距离 &lt;= maxDistance）的商品，避免返回与图片无关的商品。
     * </p>
     */
    @Select("<script>" +
            "SELECT p.id FROM product p JOIN (" +
            "  SELECT product_id, MIN(embedding &lt;=&gt; #{embedding}::vector) AS distance " +
            "  FROM photo WHERE embedding IS NOT NULL GROUP BY product_id" +
            ") tmp ON p.id = tmp.product_id " +
            "WHERE p.status = 1 AND tmp.distance &lt;= #{maxDistance} " +
            "ORDER BY " +
            "CASE WHEN #{sort} = 0 THEN p.sale_count END DESC, " +
            "CASE WHEN #{sort} = 1 THEN p.price END DESC, " +
            "CASE WHEN #{sort} = 2 THEN p.price END ASC, " +
            "tmp.distance ASC, p.id ASC " +
            "OFFSET #{offset} LIMIT #{limit}" +
            "</script>")
    List<Long> selectSimilarProductIdsByPage(@Param("embedding") String embedding,
                                             @Param("maxDistance") double maxDistance,
                                             @Param("offset") long offset,
                                             @Param("limit") int limit,
                                             @Param("sort") int sort);

    /**
     * 统计相似商品数量
     *
     * @param embedding   向量数组
     * @param maxDistance 相似度阈值（余弦距离上限）
     * @return 相似商品数量
     */
    @Select("<script>" +
            "SELECT COUNT(*) FROM (" +
            "  SELECT ph.product_id FROM photo ph " +
            "  JOIN product p ON p.id = ph.product_id " +
            "  WHERE ph.embedding IS NOT NULL AND p.status = 1 " +
            "  GROUP BY ph.product_id " +
            "  HAVING MIN(ph.embedding &lt;=&gt; #{embedding}::vector) &lt;= #{maxDistance}" +
            ") tmp" +
            "</script>")
    Long countSimilarProducts(@Param("embedding") String embedding,
                              @Param("maxDistance") double maxDistance);
}
