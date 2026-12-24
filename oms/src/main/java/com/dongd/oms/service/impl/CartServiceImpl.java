package com.dongd.oms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.pojo.dto.oms.CartDto;
import com.dongd.common.pojo.dto.oms.FreightCalcResult;
import com.dongd.common.pojo.dto.pms.ProductDto;
import com.dongd.common.pojo.dto.pms.SkuStockDto;
import com.dongd.common.pojo.dto.sms.FullReductionDto;
import com.dongd.common.pojo.dto.sms.LadderDto;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.oms.feign.PmsFeignService;
import com.dongd.oms.feign.SmsFeignService;
import com.dongd.oms.mapper.CartMapper;
import com.dongd.oms.pojo.dto.FreightCalcItem;
import com.dongd.oms.pojo.entity.Cart;
import com.dongd.oms.pojo.vo.CartVo;
import com.dongd.oms.service.ICartService;
import com.dongd.oms.service.IFreightService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * <p>
 * 购物车 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl extends ServiceImpl<CartMapper, Cart> implements ICartService {

    private final PmsFeignService pmsFeignService;
    private final SmsFeignService smsFeignService;
    private final IFreightService freightService;
    private final StringRedisTemplate template;

    @Override
    public Result<List<CartVo>> listByMemberId() {
        Long memberId = UserHolder.getUserId();
        String dataKey = buildDataKeyWithCurrentVersion(memberId);
        try {
            String cached = template.opsForValue().get(dataKey);
            if (cached != null) {
                return Result.success(JSONUtil.toList(cached, CartVo.class));
            }
        } catch (Exception e) {
            log.warn("读取购物车缓存失败, memberId={}: {}", memberId, e.getMessage());
            return Result.success(queryCartList(memberId));
        }
        List<CartVo> cartVos = queryCartList(memberId);
        try {
            template.opsForValue().set(dataKey, JSONUtil.toJsonStr(cartVos),
                    RedisConstant.CART_USER_TTL, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("写入购物车缓存失败, memberId={}: {}", memberId, e.getMessage());
        }
        return Result.success(cartVos);
    }

    private List<CartVo> queryCartList(Long memberId) {
        List<Cart> cartList = lambdaQuery()
                .eq(Cart::getMemberId, memberId)
                .list();
        return BeanUtil.copyToList(cartList, CartVo.class);
    }

    /**
     * 获取当前版本号对应的数据key；版本号在每次写操作提交后递增，
     * 旧版本数据key不再被读取并随TTL自动过期，避免删缓存后并发回填旧数据。
     */
    private String buildDataKeyWithCurrentVersion(Long memberId) {
        String versionKey = RedisConstant.CART_USER_VERSION + memberId;
        String version = null;
        try {
            version = template.opsForValue().get(versionKey);
            if (StrUtil.isBlank(version)) {
                template.opsForValue().setIfAbsent(versionKey, "0");
                version = template.opsForValue().get(versionKey);
            }
        } catch (Exception e) {
            log.warn("获取购物车缓存版本失败, memberId={}: {}", memberId, e.getMessage());
        }
        if (StrUtil.isBlank(version)) {
            version = "0";
        }
        return RedisConstant.CART_USER_DATA + memberId + ":" + version;
    }

    @Override
    public void evictCache(Long memberId) {
        if (memberId == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    bumpCacheVersion(memberId);
                }
            });
        } else {
            bumpCacheVersion(memberId);
        }
    }

    private void bumpCacheVersion(Long memberId) {
        try {
            template.opsForValue().increment(RedisConstant.CART_USER_VERSION + memberId);
        } catch (Exception e) {
            log.warn("刷新购物车缓存版本失败, memberId={}: {}", memberId, e.getMessage());
        }
    }

    @Override
    public Result<Void> add(CartDto cartDto) {
        if (cartDto.getQuantity() == null || cartDto.getQuantity() <= 0) {
            return Result.error("商品数量必须大于0");
        }
        Cart cart = BeanUtil.copyProperties(cartDto, Cart.class);
        cart.setId(null);
        cart.setMemberId(UserHolder.getUserId());
        ProductDto productDto = pmsFeignService.getProductById(cartDto.getProductId()).getData();
        if (productDto == null) {
            return Result.error("商品不存在");
        }
        if (productDto.getPromotionType() != null && productDto.getPromotionType() == 4) {
            return Result.error("秒杀商品不能加入购物车");
        }
        SkuStockDto skuStockDto = findSku(cartDto.getProductId(), cartDto.getSkuId());
        if (skuStockDto == null) {
            return Result.error("商品规格不存在");
        }
        cart.setProductSn(productDto.getProductSn());
        cart.setProductName(productDto.getName());
        cart.setCover(productDto.getCover());
        cart.setSkuCode(skuStockDto.getSkuCode());

        BigDecimal price = calculateAmount(productDto, skuStockDto, cart.getQuantity());
        cart.setAmount(price);
        cart.setFreightAmount(calculateFreight(productDto, cart.getQuantity(), price));
        save(cart);
        evictCache(cart.getMemberId());
        return Result.success();
    }

    @Override
    public Result<Void> updateQuantity(Long cartId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            return Result.error("商品数量必须大于0");
        }
        Cart cart = getById(cartId);
        if (cart == null) {
            return Result.error("购物车商品不存在");
        }
        if (!cart.getMemberId().equals(UserHolder.getUserId())) {
            return Result.error("无权操作该购物车商品");
        }
        ProductDto productDto = pmsFeignService.getProductById(cart.getProductId()).getData();
        if (productDto == null) {
            return Result.error("商品不存在");
        }
        SkuStockDto skuStockDto = findSku(cart.getProductId(), cart.getSkuId());
        if (skuStockDto == null) {
            return Result.error("商品规格不存在");
        }

        cart.setQuantity(quantity);
        BigDecimal amount = calculateAmount(productDto, skuStockDto, quantity);
        cart.setAmount(amount);
        cart.setFreightAmount(calculateFreight(productDto, quantity, amount));
        updateById(cart);
        evictCache(cart.getMemberId());
        return Result.success();
    }

    @Override
    public Result<Void> updateSpecs(CartDto cartDto) {
        if (cartDto.getId() == null) {
            return Result.error("购物车id不能为空");
        }
        Cart existing = getById(cartDto.getId());
        if (existing == null) {
            return Result.error("购物车商品不存在");
        }
        if (!existing.getMemberId().equals(UserHolder.getUserId())) {
            return Result.error("无权操作该购物车商品");
        }
        ProductDto productDto = pmsFeignService.getProductById(existing.getProductId()).getData();
        if (productDto == null) {
            return Result.error("商品不存在");
        }
        if (productDto.getPromotionType() != null && productDto.getPromotionType() == 4) {
            return Result.error("秒杀商品不能加入购物车");
        }
        SkuStockDto skuStockDto = findSku(existing.getProductId(), cartDto.getSkuId());
        if (skuStockDto == null) {
            return Result.error("商品规格不存在");
        }
        Integer quantity = cartDto.getQuantity() != null ? cartDto.getQuantity() : existing.getQuantity();
        if (quantity == null || quantity <= 0) {
            return Result.error("商品数量必须大于0");
        }
        existing.setSkuId(skuStockDto.getId());
        existing.setSkuCode(skuStockDto.getSkuCode());
        existing.setSpecs(cartDto.getSpecs());
        existing.setQuantity(quantity);
        BigDecimal amount = calculateAmount(productDto, skuStockDto, quantity);
        existing.setAmount(amount);
        existing.setFreightAmount(calculateFreight(productDto, quantity, amount));
        updateById(existing);
        evictCache(existing.getMemberId());
        return Result.success();
    }

    private SkuStockDto findSku(Long productId, Long skuId) {
        if (skuId == null) {
            return null;
        }
        List<SkuStockDto> skuList = pmsFeignService.listByProductId(productId).getData();
        if (CollUtil.isEmpty(skuList)) {
            return null;
        }
        return skuList.stream()
                .filter(sku -> skuId.equals(sku.getId()))
                .findFirst()
                .orElse(null);
    }

    private BigDecimal calculateAmount(ProductDto productDto, SkuStockDto skuStockDto, int quantity) {
        BigDecimal basePrice = skuStockDto.getPrice();
        BigDecimal quantityValue = BigDecimal.valueOf(quantity);
        BigDecimal amount = basePrice.multiply(quantityValue);
        Byte type = productDto.getPromotionType();
        if (type == null) {
            return amount;
        }
        switch (type) {
            case 1 -> {
                if (skuStockDto.getPromotionPrice() != null) {
                    amount = skuStockDto.getPromotionPrice().multiply(quantityValue);
                }
            }
            case 2 -> {
                List<LadderDto> ladderList = smsFeignService.listLadderByProductId(productDto.getId()).getData();
                if (CollUtil.isNotEmpty(ladderList)) {
                    LadderDto ladderDto = ladderList.stream()
                            .filter(item -> item.getProductCount() != null && quantity >= item.getProductCount())
                            .max(Comparator.comparing(LadderDto::getProductCount))
                            .orElse(null);
                    if (ladderDto != null && ladderDto.getDiscount() != null) {
                        amount = basePrice.multiply(quantityValue.multiply(ladderDto.getDiscount()));
                    }
                }
            }
            case 3 -> {
                List<FullReductionDto> fullReductionList = smsFeignService.listFullReductionByProductId(productDto.getId()).getData();
                if (CollUtil.isNotEmpty(fullReductionList)) {
                    BigDecimal sumPrice = amount;
                    FullReductionDto fullReductionDto = fullReductionList.stream()
                            .filter(item -> item.getFullPrice() != null && sumPrice.compareTo(item.getFullPrice()) >= 0)
                            .max(Comparator.comparing(FullReductionDto::getFullPrice))
                            .orElse(null);
                    if (fullReductionDto != null && fullReductionDto.getReducePrice() != null) {
                        amount = sumPrice.subtract(fullReductionDto.getReducePrice()).max(BigDecimal.ZERO);
                    }
                }
            }
            default -> {
            }
        }
        return amount;
    }

    /**
     * 购物车运费仅作展示预估，无法确定收货地区，地区规则在结算页按收货地址重新计算。
     * 运费模板异常时不阻断加购，展示为0并在结算时给出明确提示。
     */
    private BigDecimal calculateFreight(ProductDto productDto, int quantity, BigDecimal goodsAmount) {
        if (productDto.getFreightId() == null) {
            return BigDecimal.ZERO;
        }
        try {
            FreightCalcItem item = new FreightCalcItem(productDto.getId(), productDto.getFreightId(),
                    productDto.getWeight(), quantity);
            FreightCalcResult result = freightService.calculate(List.of(item), null, null, goodsAmount);
            return result.getTotalAmount() == null ? BigDecimal.ZERO : result.getTotalAmount();
        } catch (Exception e) {
            log.warn("购物车运费预估失败, productId={}, freightId={}: {}",
                    productDto.getId(), productDto.getFreightId(), e.getMessage());
            return BigDecimal.ZERO;
        }
    }
}
