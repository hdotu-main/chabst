create extension if not exists vector;

create table public.attribute
(
    id           serial
        primary key,
    name         varchar(50) not null,
    type         smallint    default 0 not null,
    search_type  smallint    default 1 not null,
    select_type  smallint    default 1 not null,
    select_value text
);
comment on table public.attribute is '商品属性';
comment on column public.attribute.id is '主键id';
comment on column public.attribute.name is '名称';
comment on column public.attribute.type is '属性类型 0-规格 1-参数';
comment on column public.attribute.search_type is '搜索类型 0-不需要 1-不需要';
comment on column public.attribute.select_type is '可选类型 0-需要 1- 不需要';
comment on column public.attribute.select_value is '值用分号分隔';

create table public.attribute_attribute_group_relation
(
    id                 serial
        primary key,
    attribute_id       integer not null,
    attribute_group_id integer not null,
    constraint attribute_attribute_group_rel_attribute_id_attribute_group__key
        unique (attribute_id, attribute_group_id)
);
comment on table public.attribute_attribute_group_relation is '属性分组关联';
comment on column public.attribute_attribute_group_relation.id is '主键id';
comment on column public.attribute_attribute_group_relation.attribute_id is '商品属性id';
comment on column public.attribute_attribute_group_relation.attribute_group_id is '商品属性分组id';

create table public.attribute_group
(
    id          serial
        primary key,
    name        varchar(50) not null
        unique,
    category_id integer
);
comment on table public.attribute_group is '属性分组';
comment on column public.attribute_group.id is '主键id';
comment on column public.attribute_group.name is '名称';
comment on column public.attribute_group.category_id is '种类id';

create table public.attribute_value
(
    id              serial
        primary key,
    product_id      integer      not null,
    attribute_id    integer      not null,
    attribute_name  varchar(255) not null,
    attribute_value text         not null
);
comment on table public.attribute_value is '商品参数值';
comment on column public.attribute_value.id is '主键id';
comment on column public.attribute_value.product_id is '商品id';
comment on column public.attribute_value.attribute_id is '商品属性id';
comment on column public.attribute_value.attribute_name is '属性名';
comment on column public.attribute_value.attribute_value is '参数值 多个值用逗号隔开';

create table public.brand
(
    id          serial
        primary key,
    name        varchar(100) not null,
    brand_story text,
    logo        text,
    status      smallint     default 1 not null
);
comment on table public.brand is '品牌';
comment on column public.brand.id is '主键id';
comment on column public.brand.name is '名称';
comment on column public.brand.brand_story is '品牌故事';
comment on column public.brand.logo is 'logo';
comment on column public.brand.status is '显示状态 0-不显示 1-显示';

create table public.category
(
    id                serial
        primary key,
    parent_id         integer     default 0 not null,
    level             smallint    default 1 not null,
    name              varchar(50) not null
        unique,
    product_unit      varchar(10) not null,
    product_count     integer     default 0 not null,
    navigation_status smallint    default 1 not null,
    status            smallint    default 1 not null,
    icon              text
);
comment on table public.category is '商品分类';
comment on column public.category.id is '主键id';
comment on column public.category.parent_id is '父级id';
comment on column public.category.level is '三级分类 1,2,3';
comment on column public.category.name is '名称';
comment on column public.category.product_unit is '商品单位';
comment on column public.category.product_count is '商品数量';
comment on column public.category.navigation_status is '导航状态 0-不显示 1-显示';
comment on column public.category.status is '显示状态 0-不显示 1-显示';
comment on column public.category.icon is '图标';

create table public.category_attribute_relation
(
    id           serial
        primary key,
    category_id  integer not null,
    attribute_id integer not null,
    constraint category_attribute_relation_category_id_attribute_id_key
        unique (category_id, attribute_id)
);
comment on table public.category_attribute_relation is '分类属性关联';
comment on column public.category_attribute_relation.id is '主键id';
comment on column public.category_attribute_relation.category_id is '商品分类id';
comment on column public.category_attribute_relation.attribute_id is '商品属性id';

create table public.category_brand_relation
(
    id          serial
        primary key,
    category_id integer not null,
    brand_id    integer not null
);
comment on table public.category_brand_relation is '分类品牌关系表';
comment on column public.category_brand_relation.id is '主键id';
comment on column public.category_brand_relation.category_id is '分类id';
comment on column public.category_brand_relation.brand_id is '品牌id';

create table public.comment_picture
(
    id                 serial
        primary key,
    product_comment_id integer not null,
    url                text    not null
);
comment on table public.comment_picture is '商品评论附带照片';
comment on column public.comment_picture.id is '主键id';
comment on column public.comment_picture.product_comment_id is '商品评论id';
comment on column public.comment_picture.url is '图片路径';
create index idx_comment
    on public.comment_picture (product_comment_id);

create table public.discussion
(
    id            serial
        primary key,
    member_id     integer     not null,
    member_name   varchar(50) not null,
    member_avatar text        not null,
    product_id    integer     not null,
    level         smallint    default 0 not null,
    create_time   timestamp   default CURRENT_TIMESTAMP not null,
    owner_id      integer,
    reply_count   integer     default 0 not null,
    like_count    integer     default 0 not null,
    content       text        not null
);
comment on table public.discussion is '商品讨论';
comment on column public.discussion.id is '主键id';
comment on column public.discussion.member_id is '会员id';
comment on column public.discussion.member_name is '会员名称';
comment on column public.discussion.member_avatar is '会员头像';
comment on column public.discussion.product_id is '商品id';
comment on column public.discussion.level is '讨论层级 0-题主 1-回复';
comment on column public.discussion.create_time is '创建时间';
comment on column public.discussion.owner_id is '层id';
comment on column public.discussion.reply_count is '回复数';
comment on column public.discussion.like_count is '点赞数';
comment on column public.discussion.content is '内容';
create index idx_product_level_time
    on public.discussion (product_id, level, create_time);
create index idx_product_member_level_time
    on public.discussion (product_id, member_id, level, create_time);
create index idx_product_time
    on public.discussion (product_id, create_time);

create table public.follow_brand
(
    id          bigserial
        primary key,
    member_id   bigint    not null,
    brand_id    bigint    not null,
    create_time timestamp default CURRENT_TIMESTAMP not null
);
comment on table public.follow_brand is '品牌关注表，用于记录会员关注品牌的关系';
comment on column public.follow_brand.id is '主键ID，自增';
comment on column public.follow_brand.member_id is '会员ID，关联到CRM模块的member表';
comment on column public.follow_brand.brand_id is '品牌ID，关联到brand表，表示会员关注的是哪个品牌';
comment on column public.follow_brand.create_time is '创建时间，记录关注行为发生的时间';
create index idx_follow_brand_brand
    on public.follow_brand (brand_id);
create index idx_follow_brand_member
    on public.follow_brand (member_id);
create index idx_follow_brand_member_brand
    on public.follow_brand (member_id, brand_id);
create unique index uk_follow_brand_member_brand
    on public.follow_brand (member_id, brand_id);

create table public.photo
(
    id         serial
        primary key,
    product_id integer      not null,
    url        text         not null,
    type       integer,
    embedding  vector(1024)
);
comment on table public.photo is '图片';
comment on column public.photo.id is '主键id';
comment on column public.photo.product_id is '商品id';
comment on column public.photo.url is '图片url';
comment on column public.photo.type is '图片类型 0-展示图片 1-详情图片';
create index idx_album_id
    on public.photo (product_id);

create table public.product
(
    id                   serial
        primary key,
    product_sn           varchar(50)    not null
        unique,
    category_id          integer        not null,
    category_name        varchar(50)    not null,
    brand_id             integer        not null,
    brand_name           varchar(100)   not null,
    freight_id           integer        not null,
    cover                text           not null,
    name                 varchar(255)   not null,
    sub_title            varchar(255)   not null,
    description          text           not null,
    status               smallint       default 1 not null,
    new_status           smallint       default 1 not null,
    recommend_status     smallint       default 0 not null,
    preview_status       smallint       default 0 not null,
    price                numeric(10, 2) not null,
    original_price       numeric(10, 2) not null,
    promotion_price      numeric(10, 2) not null,
    gift_point           integer        not null,
    points_use_limit     integer        not null,
    sale_count           integer        default 0 not null,
    unit                 varchar(10)    not null,
    weight               numeric(10, 2) not null,
    service_value        text           not null,
    promotion_limit      integer        not null,
    promotion_type       smallint       not null,
    promotion_start_time timestamp,
    promotion_end_time   timestamp,
    create_time          timestamp      default CURRENT_TIMESTAMP not null,
    update_time          timestamp      default CURRENT_TIMESTAMP not null,
    brandlogo            text,
    embedding            vector(1024)
);
comment on table public.product is '商品';
comment on column public.product.id is '主键id';
comment on column public.product.product_sn is '货号';
comment on column public.product.category_id is '商品分类id';
comment on column public.product.category_name is '商品分类名称';
comment on column public.product.brand_id is '商品品牌id';
comment on column public.product.brand_name is '商品品牌名称';
comment on column public.product.freight_id is '运费模版id';
comment on column public.product.cover is '封面';
comment on column public.product.name is '商品名称';
comment on column public.product.sub_title is '商品副标题';
comment on column public.product.description is '商品描述';
comment on column public.product.status is '商品状态：0-下架，1-上架';
comment on column public.product.new_status is '新品状态：0-非新品，1-新品';
comment on column public.product.recommend_status is '推荐状态：0-不推荐，1-推荐';
comment on column public.product.preview_status is '预告状态：0-不预告，1-预告';
comment on column public.product.price is '商品价格';
comment on column public.product.original_price is '商品原价';
comment on column public.product.promotion_price is '商品促销价格';
comment on column public.product.gift_point is '商品赠送积分';
comment on column public.product.points_use_limit is '商品积分使用上限 0-不可使用积分';
comment on column public.product.sale_count is '商品销量';
comment on column public.product.unit is '商品单位';
comment on column public.product.weight is '商品重量';
comment on column public.product.service_value is '商品服务 服务之间用分号隔开';
comment on column public.product.promotion_limit is '商品限购数量 0-不限购';
comment on column public.product.promotion_type is '商品促销类型：0-无促销，1-促销，2-阶梯，3-满减 4-限时';
comment on column public.product.promotion_start_time is '商品促销开始时间';
comment on column public.product.promotion_end_time is '商品促销结束时间';
comment on column public.product.create_time is '创建时间';
comment on column public.product.update_time is '更新时间';
comment on column public.product.brandlogo is '品牌图标';
create index idx_new_status_create_name
    on public.product (new_status, create_time, name);
create index idx_preview_status_create_name
    on public.product (preview_status, create_time, name);
create index idx_recommend_status_create_name
    on public.product (recommend_status, create_time, name);
create index idx_status_create_name
    on public.product (status, create_time, name);

create table public.product_comment
(
    id            serial
        primary key,
    product_id    integer      not null,
    product_name  varchar(255) not null,
    sku_value     text         not null,
    star          smallint     default 5 not null,
    reply_count   integer      default 0 not null,
    content       text         not null,
    member_id     integer      not null,
    member_name   varchar(50)  not null,
    member_avatar text         not null,
    status        smallint     default 1 not null,
    create_time   timestamp    default CURRENT_TIMESTAMP not null,
    order_id      integer
);
comment on table public.product_comment is '商品评价';
comment on column public.product_comment.id is '主键id';
comment on column public.product_comment.product_id is '商品id';
comment on column public.product_comment.product_name is '商品名称';
comment on column public.product_comment.sku_value is '商品规格值';
comment on column public.product_comment.star is '商品评分 1-5';
comment on column public.product_comment.reply_count is '回复数量';
comment on column public.product_comment.content is '商品评价内容';
comment on column public.product_comment.member_id is '会员id';
comment on column public.product_comment.member_name is '会员名称';
comment on column public.product_comment.member_avatar is '会员头像';
comment on column public.product_comment.status is '状态 0-不展示 1-展示';
comment on column public.product_comment.create_time is '创建时间';
comment on column public.product_comment.order_id is '订单id';
create index idx_status_create_star_reply
    on public.product_comment (status, create_time, star, reply_count);
create index idx_status_star_reply_time
    on public.product_comment (status, star, create_time, reply_count);
create index idx_status_star_time_reply
    on public.product_comment (status, reply_count, create_time, star);

create table public.product_reply
(
    id                 serial
        primary key,
    product_comment_id integer     not null,
    member_id          integer     not null,
    member_name        varchar(50) not null,
    member_avatar      text        not null,
    content            text        not null,
    type               smallint    default 0 not null,
    create_time        timestamp   default CURRENT_TIMESTAMP not null,
    product_id         integer
);
comment on table public.product_reply is '商品评价回复';
comment on column public.product_reply.id is '主键id';
comment on column public.product_reply.product_comment_id is '商品评价id';
comment on column public.product_reply.member_id is '会员id';
comment on column public.product_reply.member_name is '会员名称';
comment on column public.product_reply.member_avatar is '会员头像';
comment on column public.product_reply.content is '回复内容';
comment on column public.product_reply.type is '类型 0-普通回复 1-管理员回复';
comment on column public.product_reply.create_time is '创建时间';
comment on column public.product_reply.product_id is '商品id';
create index idx_product_create_type
    on public.product_reply (product_comment_id, create_time, type);
create index idx_product_member_create
    on public.product_reply (product_comment_id, member_id, create_time);

create table public.search_history
(
    id          bigserial
        primary key,
    user_id     bigint       not null,
    keyword     varchar(255) not null,
    create_time timestamp    default CURRENT_TIMESTAMP not null
);
create index idx_user_id
    on public.search_history (user_id);
create index idx_user_keyword
    on public.search_history (user_id, keyword);

create table public.sku_stock
(
    id              serial
        primary key,
    sku_code        varchar(50)    not null
        unique,
    product_id      integer        not null,
    price           numeric(10, 2) not null,
    stock           integer        default 0 not null,
    low_stock       integer        default 0 not null,
    lock_stock      integer        default 0 not null,
    picture         text           not null,
    sale_count      integer        default 0 not null,
    promotion_price numeric(10, 2) not null,
    sale_value      text           not null
);
comment on table public.sku_stock is '商品sku库存';
comment on column public.sku_stock.id is '主键id';
comment on column public.sku_stock.sku_code is '商品sku编码';
comment on column public.sku_stock.product_id is '商品id';
comment on column public.sku_stock.price is '商品价格';
comment on column public.sku_stock.stock is '商品库存';
comment on column public.sku_stock.low_stock is '商品库存预警值';
comment on column public.sku_stock.lock_stock is '商品锁定库存';
comment on column public.sku_stock.picture is '商品图片';
comment on column public.sku_stock.sale_count is '商品销量';
comment on column public.sku_stock.promotion_price is '商品促销价格';
comment on column public.sku_stock.sale_value is '商品销售属性,值用分号分隔';
create index idx_product_id
    on public.sku_stock (product_id);

create table public.subject
(
    id            serial
        primary key,
    title         varchar(255) not null
        unique,
    picture       text,
    description   text,
    product_count integer      default 0 not null,
    create_time   timestamp    default CURRENT_TIMESTAMP not null
);
comment on table public.subject is '专题';
comment on column public.subject.id is '专题id';
comment on column public.subject.title is '专题标题';
comment on column public.subject.picture is '专题主图';
comment on column public.subject.description is '专题描述';
comment on column public.subject.product_count is '关联产品数量';
comment on column public.subject.create_time is '专题创建时间';

create table public.subject_product_relation
(
    id         serial
        primary key,
    subject_id integer not null,
    product_id integer not null,
    constraint subject_product_relation_subject_id_product_id_key
        unique (subject_id, product_id)
);
comment on table public.subject_product_relation is '专题商品关系';
comment on column public.subject_product_relation.id is '专题商品关系id';
comment on column public.subject_product_relation.subject_id is '专题id';
comment on column public.subject_product_relation.product_id is '商品id';

create table public.undo_log
(
    id            serial
        constraint pk_undo_log
            primary key,
    branch_id     bigint       not null,
    xid           varchar(100) not null,
    context       varchar(128) not null,
    rollback_info bytea        not null,
    log_status    integer      not null,
    log_created   timestamp    not null,
    log_modified  timestamp    not null,
    constraint ux_undo_log
        unique (xid, branch_id)
);
comment on table public.undo_log is 'Seata AT模式回滚日志表';
comment on column public.undo_log.id is '主键ID';
comment on column public.undo_log.branch_id is '分支事务ID';
comment on column public.undo_log.xid is '全局事务ID';
comment on column public.undo_log.context is '上下文';
comment on column public.undo_log.rollback_info is '回滚信息';
comment on column public.undo_log.log_status is '日志状态：0-正常 1-已回滚';
comment on column public.undo_log.log_created is '创建时间';
comment on column public.undo_log.log_modified is '修改时间';

