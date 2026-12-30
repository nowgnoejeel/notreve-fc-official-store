create table product_image (
    id         bigint      not null auto_increment,
    product_id bigint      not null,
    file_name  varchar(50) not null,
    sort_order int         not null,
    primary key (id),
    constraint uk_product_image_file_name unique (file_name),
    constraint fk_product_image_product foreign key (product_id) references product (id),
    index ix_product_image_order (product_id, sort_order)
);
