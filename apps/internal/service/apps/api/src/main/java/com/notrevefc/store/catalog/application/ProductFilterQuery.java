package com.notrevefc.store.catalog.application;

import java.util.List;
import java.util.function.Function;

import com.notrevefc.store.catalog.domain.Audience;
import com.notrevefc.store.catalog.domain.Category;
import com.notrevefc.store.catalog.domain.KitType;
import com.notrevefc.store.catalog.domain.Product;
import com.notrevefc.store.catalog.domain.Size;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

/** 조건에 맞는 상품에 있는 값을 중복 없이 찾는다. 순서는 정하지 않는다. */
@Component
class ProductFilterQuery {

    private final EntityManager entityManager;

    ProductFilterQuery(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    List<Category> categories(Specification<Product> condition) {
        return distinct(Category.class, condition, product -> product.get("category"));
    }

    List<Audience> audiences(Specification<Product> condition) {
        return distinct(Audience.class, condition, product -> product.get("audience"));
    }

    List<KitType> kitTypes(Specification<Product> condition) {
        return distinct(KitType.class, condition, product -> product.get("kitType"));
    }

    List<Size> sizes(Specification<Product> condition) {
        return distinct(Size.class, condition, product -> product.join("variants").get("size"));
    }

    List<Long> variantIds(Specification<Product> condition) {
        return distinct(Long.class, condition, product -> product.join("variants").get("id"));
    }

    private <T> List<T> distinct(Class<T> type, Specification<Product> condition,
            Function<Root<Product>, Expression<T>> value) {
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<T> query = builder.createQuery(type);
        Root<Product> product = query.from(Product.class);
        Expression<T> selected = value.apply(product);
        query.select(selected).distinct(true)
                .where(condition.toPredicate(product, query, builder), builder.isNotNull(selected));
        return entityManager.createQuery(query).getResultList();
    }
}
