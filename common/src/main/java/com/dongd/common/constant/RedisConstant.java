package com.dongd.common.constant;

public class RedisConstant {

    public static final String CATEGORY_KEY = "category:tree";
    public static final String CATEGORY_LOCK = "category-lock";
    public static final Long CATEGORY_TTL = 60L;

    public static final String BRAND_KEY = "brand:category-id:";
    public static final String BRAND_LOCK = "brand-lock";
    public static final Long BRAND_TTL = 60L;

    public static final String PUBLISHER = "publisher:";
    public static final String RECEIVER = "receiver:";

    public static final String INTEREST = "interest:";
    public static final String HISTORY = "history:";

    public static final String UNREAD_NOTICE = "unread:notice:";
    public static final String UNREAD_CHAT = "unread:chat:";
    public static final String UNREAD_COMMENT_REPLY = "unread:comment-reply:";
    public static final String UNREAD_DISCUSSION = "unread:discussion:";

    public static final String CHAT_LAST = "chat:last:";
    public static final Long CHAT_LAST_TTL = 30L;

    public static final String DIALOGUE_META = "dialogue:meta:";
    public static final Long DIALOGUE_META_TTL = 30L;

    public static final String LIKE_DISCUSSION = "like:discussion:";
    public static final String LIKE_STRATEGY = "like:strategy:";
    public static final String LIKE_COMMENT = "like:comment:";
    public static final String LIKE_REPLY = "like:reply:";

    public static final String LIKE = "like:";
    public static final String REPLY = "reply:";
    public static final String SUBJECT = "subject";
    public static final String COUPON = "coupon";

    /** 点赞目标元数据缓存（作者/分类），key 后缀：{likeType}:{targetId} */
    public static final String LIKE_TARGET_META = "like:target:meta:";
    public static final Long LIKE_TARGET_META_TTL = 30L;

    /** 收藏缓存：用户收藏集合（ZSet，score 为收藏时间毫秒） */
    public static final String FAVORITE_STRATEGY = "favorite:strategy:";
    public static final String FAVORITE_PRODUCT = "favorite:product:";
    /** 收藏缓存是否已从数据库初始化 */
    public static final String FAVORITE_STRATEGY_LOADED = "favorite:strategy:loaded:";
    public static final String FAVORITE_PRODUCT_LOADED = "favorite:product:loaded:";
    public static final String FAVORITE_STRATEGY_LOAD_LOCK = "favorite:strategy:load:lock:";
    public static final String FAVORITE_PRODUCT_LOAD_LOCK = "favorite:product:load:lock:";
    public static final Long FAVORITE_CACHE_TTL = 24L;
    /** 收藏攻略的元数据缓存（分类id） */
    public static final String FAVORITE_STRATEGY_META = "favorite:strategy:meta:";
    public static final Long FAVORITE_STRATEGY_META_TTL = 30L;

    /** 互动数据待落库队列 */
    public static final String INTERACTION_PENDING_COUNTS = "interaction:pending:counts";
    public static final String FAVORITE_PENDING_OPS = "favorite:pending:ops";
    public static final String INTERACTION_SYNC_LOCK = "interaction:sync:lock";
    public static final Long INTERACTION_SYNC_LOCK_TTL = 10L;

    public static final String PRODUCT_HISTORY = "product:history:";

    public static final String CART_USER_VERSION = "cart:user:version:";
    public static final String CART_USER_DATA = "cart:user:data:";
    public static final Long CART_USER_TTL = 30L;

    public static final String MEMBER_BASIC_VERSION = "member:basic:version:";
    public static final String MEMBER_BASIC_DATA = "member:basic:data:";
    public static final Long MEMBER_BASIC_TTL = 30L;

    public static final String MEMBER_UNREAD_VERSION = "member:unread:version:";
    public static final String MEMBER_UNREAD_DATA = "member:unread:data:";
    public static final Long MEMBER_UNREAD_TTL = 30L;

    public static final String SSO_TOKEN = "sso:token:";

    public static final String STRATEGY_PRODUCT_RANK = "strategy:product:rank:";
    public static final Long STRATEGY_PRODUCT_RANK_TTL = 10L;

    public static final String CAPTCHA = "captcha:";
    public static final String CODE = "code:";
    public static final String LOCK_CODE = "lock:code:";
    public static final String LOCK_VIEW = "lock:view:";

    public static final Long EXPIRE_CAPTCHA_CODE = 5L;
    public static final Long EXPIRE_HISTORY = 3L;
}
