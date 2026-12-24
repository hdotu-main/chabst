create extension if not exists vector;

create table public.admin
(
    id              serial
        primary key,
    username        varchar(20)  not null,
    nick_name       varchar(50)  not null,
    icon            text,
    status          smallint     default 1 not null,
    create_time     timestamp    default CURRENT_TIMESTAMP not null,
    password        varchar(255) not null,
    last_login_time timestamp
);
comment on table public.admin is '管理员';
comment on column public.admin.id is '主键ID';
comment on column public.admin.username is '用户名';
comment on column public.admin.nick_name is '昵称';
comment on column public.admin.icon is '头像';
comment on column public.admin.status is '状态：0->禁用；1->启用';
comment on column public.admin.create_time is '创建时间';
create index idx_a_status_create_time
    on public.admin (status, create_time);

create table public.chat
(
    id          serial
        primary key,
    member_id   integer   not null,
    target_id   integer   not null,
    content     text      not null,
    create_time timestamp default CURRENT_TIMESTAMP
);
comment on table public.chat is '私聊内容表';
comment on column public.chat.id is '主键ID';
comment on column public.chat.member_id is '用户ID';
comment on column public.chat.target_id is '目标id';
comment on column public.chat.content is '内容';
comment on column public.chat.create_time is '创建时间';
create index idx_create_user_target
    on public.chat (create_time, member_id, target_id);

create table public.dialogue
(
    id           serial
        primary key,
    member_id    integer not null,
    target_id    integer not null,
    member_field integer generated always as (LEAST(member_id, target_id)) stored,
    target_field integer generated always as (GREATEST(member_id, target_id)) stored,
    constraint dialogue_chk_1
        check (member_id <> target_id),
    constraint uk_user_target
        unique (member_field, target_field)
);
comment on table public.dialogue is '私聊表';
comment on column public.dialogue.id is '主键id';
comment on column public.dialogue.member_id is '用户id';
comment on column public.dialogue.target_id is '目标id';
create index idx_member_target
    on public.dialogue (member_id, target_id);

create table public.favorite_product
(
    id          serial
        primary key,
    member_id   integer   not null,
    product_id  integer   not null,
    create_time timestamp default CURRENT_TIMESTAMP not null
);
comment on column public.favorite_product.id is '收藏id';
comment on column public.favorite_product.member_id is '会员id';
comment on column public.favorite_product.product_id is '商品id';
comment on column public.favorite_product.create_time is '收藏时间';
create unique index favorite_product_member_id_product_id_idx
    on public.favorite_product (member_id, product_id);
create unique index favorite_product_member_id_product_id_idx1
    on public.favorite_product (member_id, product_id);

create table public.favorite_strategy
(
    id          serial
        primary key,
    member_id   integer   not null,
    strategy_id integer   not null,
    create_time timestamp default CURRENT_TIMESTAMP not null
);
comment on table public.favorite_strategy is '收藏的博客';
comment on column public.favorite_strategy.id is '主键id';
comment on column public.favorite_strategy.member_id is '会员ID';
comment on column public.favorite_strategy.strategy_id is '攻略ID';
comment on column public.favorite_strategy.create_time is '创建时间';
create unique index favorite_strategy_member_id_strategy_id_idx
    on public.favorite_strategy (member_id, strategy_id);
create index idx_fs_member_create
    on public.favorite_strategy (member_id, create_time);
create index idx_fs_strategy_id
    on public.favorite_strategy (strategy_id);

create table public.follow
(
    id          serial
        primary key,
    member_id   integer   not null,
    follow_id   integer   not null,
    create_time timestamp default CURRENT_TIMESTAMP,
    constraint uk_user_follow
        unique (member_id, follow_id)
);
comment on table public.follow is '关注表';
comment on column public.follow.id is '主键ID';
comment on column public.follow.member_id is '用户ID';
comment on column public.follow.follow_id is '被关注用户ID';
comment on column public.follow.create_time is '创建时间';
create index idx_user_follow_create
    on public.follow (member_id, follow_id, create_time);
create index idx_follow_follow_id
    on public.follow (follow_id);

create table public.member
(
    id             serial
        primary key,
    nickname       varchar(50)  not null
        unique,
    avatar         text,
    gender         smallint     default 0,
    birthday       timestamp,
    job            varchar(50),
    description    text,
    points         integer      default 0,
    like_count     integer      default 0,
    strategy_count integer      default 0,
    follow_count   integer      default 0,
    fan_count      integer      default 0,
    username       varchar(50)  not null,
    password       varchar(255) not null,
    phone          varchar(20)  not null,
    province       varchar(50),
    status         smallint     not null,
    create_time    timestamp    default CURRENT_TIMESTAMP not null
);
comment on table public.member is '会员表';
comment on column public.member.id is '用户id';
comment on column public.member.nickname is '昵称';
comment on column public.member.avatar is '头像';
comment on column public.member.gender is '性别';
comment on column public.member.birthday is '生日';
comment on column public.member.job is '职业';
comment on column public.member.description is '简介';
comment on column public.member.points is '积分';
comment on column public.member.like_count is '点赞数';
comment on column public.member.strategy_count is '攻略文章数';
comment on column public.member.follow_count is '关注数';
comment on column public.member.fan_count is '粉丝数';
create index idx_nickname_fan
    on public.member (nickname, fan_count);

create table public.member_address
(
    id             serial
        primary key,
    member_id      integer     not null,
    member_name    varchar(50) not null,
    phone          varchar(11) not null,
    post_code      varchar(10),
    province       varchar(50),
    city           varchar(50),
    region         varchar(50),
    detail_address text,
    default_status smallint    default 1 not null
);
comment on table public.member_address is '会员地址表';
comment on column public.member_address.id is '会员地址id';
comment on column public.member_address.member_id is '会员id';
comment on column public.member_address.member_name is '会员名称';
comment on column public.member_address.phone is '会员手机号码';
comment on column public.member_address.post_code is '会员邮编';
comment on column public.member_address.province is '会员所在省份';
comment on column public.member_address.city is '会员所在城市';
comment on column public.member_address.region is '会员所在区/县';
comment on column public.member_address.detail_address is '会员详细地址';
comment on column public.member_address.default_status is '会员默认地址状态 0-否 1-是';
create index idx_member_id
    on public.member_address (member_id);

create table public.picture
(
    id          serial
        primary key,
    strategy_id integer not null,
    url         text    not null,
    member_id   integer
);
comment on table public.picture is '攻略图片';
comment on column public.picture.id is '主键id';
comment on column public.picture.strategy_id is '攻略id';
comment on column public.picture.url is '图片路径';
comment on column public.picture.member_id is '会员id';
create index idx_strategy
    on public.picture (strategy_id);

create table public.strategy
(
    id               serial
        primary key,
    member_id        integer     not null,
    member_name      varchar(50),
    member_avatar    text,
    category_id      integer,
    product_id       integer,
    topic_id         integer,
    topic_name       varchar(50),
    title            varchar(50),
    content          text,
    like_count       bigint      default 0,
    comment_count    bigint      default 0,
    favorite_count   bigint      default 0,
    status           smallint    default 3,
    violation_reason smallint,
    create_time      timestamp   not null,
    pic_sequence     text
);
comment on table public.strategy is '攻略';
comment on column public.strategy.id is '主键id';
comment on column public.strategy.member_id is '会员ID';
comment on column public.strategy.member_name is '会员名称';
comment on column public.strategy.member_avatar is '会员头像';
comment on column public.strategy.category_id is '分类ID';
comment on column public.strategy.product_id is '商品ID';
comment on column public.strategy.topic_id is '话题id';
comment on column public.strategy.topic_name is '话题名称';
comment on column public.strategy.title is '标题';
comment on column public.strategy.content is '内容';
comment on column public.strategy.like_count is '点赞次数';
comment on column public.strategy.comment_count is '评论次数';
comment on column public.strategy.favorite_count is '收藏次数';
comment on column public.strategy.status is '状态 0:通过 1:违规 2:审核中 3:编辑中';
comment on column public.strategy.violation_reason is '违规原因 0:标题违规 1:封面违规 2:内容违规';
comment on column public.strategy.create_time is '创建时间';
comment on column public.strategy.pic_sequence is '图片顺序';
create index idx_status_category_title_like
    on public.strategy (status, category_id, title, like_count);
create index idx_status_create_category_like
    on public.strategy (status, create_time, category_id, like_count);
create index idx_status_member_create_title
    on public.strategy (status, member_id, create_time, title);
create index idx_status_member_like_title
    on public.strategy (status, member_id, like_count, title);

create table public.strategy_comment
(
    id          serial
        primary key,
    strategy_id integer   not null,
    member_id   integer   not null,
    content     text      not null,
    like_count  bigint    default 0,
    create_time timestamp not null
);
comment on table public.strategy_comment is '攻略评论表';
comment on column public.strategy_comment.id is '主键ID';
comment on column public.strategy_comment.strategy_id is '攻略ID';
comment on column public.strategy_comment.member_id is '用户ID';
comment on column public.strategy_comment.content is '内容';
comment on column public.strategy_comment.like_count is '点赞次数';
comment on column public.strategy_comment.create_time is '创建时间';
create index idx_blog_user
    on public.strategy_comment (strategy_id, member_id);

create table public.strategy_reply
(
    id          serial
        primary key,
    comment_id  integer     not null,
    member_id   integer     not null,
    target_name varchar(50),
    content     text        not null,
    like_count  bigint      default 0,
    create_time timestamp   not null
);
comment on table public.strategy_reply is '攻略回复表';
comment on column public.strategy_reply.id is '主键ID';
comment on column public.strategy_reply.comment_id is '评论ID';
comment on column public.strategy_reply.member_id is '用户ID';
comment on column public.strategy_reply.target_name is '目标昵称';
comment on column public.strategy_reply.content is '内容';
comment on column public.strategy_reply.like_count is '点赞次数';
comment on column public.strategy_reply.create_time is '创建时间';
create index idx_sr_comment_user
    on public.strategy_reply (comment_id, member_id);

create table public.topic
(
    id          serial
        primary key,
    name        varchar(50) not null,
    create_time timestamp   default CURRENT_TIMESTAMP not null,
    popularity  integer     default 0 not null
);
comment on table public.topic is '话题';
comment on column public.topic.id is '主键id';
comment on column public.topic.name is '话题名称';
comment on column public.topic.create_time is '创建时间';
comment on column public.topic.popularity is '热度';
create index idx_name_create
    on public.topic (name, create_time);
create index idx_popular_create
    on public.topic (popularity, create_time);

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

create table public.vector_store
(
    id        uuid         not null
        primary key,
    content   text,
    metadata  jsonb,
    embedding vector(1024)
);
create index vector_store_embedding_idx
    on public.vector_store using hnsw (embedding vector_cosine_ops);

