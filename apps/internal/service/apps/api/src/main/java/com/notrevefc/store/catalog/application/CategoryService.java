package com.notrevefc.store.catalog.application;

import java.util.Comparator;
import java.util.List;

import com.notrevefc.store.catalog.domain.CatalogErrorCode;
import com.notrevefc.store.catalog.domain.Category;
import com.notrevefc.store.catalog.domain.CategoryGroup;
import com.notrevefc.store.catalog.domain.CategoryRepository;
import com.notrevefc.store.catalog.domain.ProductType;
import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.common.ConstraintViolations;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 카테고리를 바꾸는 작업은 순서가 겹치거나 서로 교착되지 않도록 모두 목록을 먼저 잠근다. */
@Service
public class CategoryService {

    private static final String NAME_UNIQUE_KEY = "uk_category_group_name";

    private final CategoryRepository categories;

    CategoryService(CategoryRepository categories) {
        this.categories = categories;
    }

    /** 묶음과 묶음 안의 순서대로 반환한다. */
    @Transactional(readOnly = true)
    public List<Category> list() {
        return categories.findAll().stream()
                .sorted(Comparator.comparing(Category::getGroup).thenComparing(Category::getSortOrder))
                .toList();
    }

    @Transactional
    public Category add(CategoryGroup group, String name, ProductType productType) {
        categories.lockList();
        return save(new Category(group, name, productType, nextSortOrder(group)));
    }

    @Transactional
    public Category change(long categoryId, CategoryGroup group, String name) {
        Category category = lockCategory(categoryId);
        if (category.getGroup() != group) {
            category.moveTo(group, nextSortOrder(group));
        }
        category.rename(name);
        return save(category);
    }

    /** @param categoryIds 묶음의 모든 카테고리 ID를 한 번씩 담은 새 순서 */
    @Transactional
    public void changeOrder(CategoryGroup group, List<Long> categoryIds) {
        categories.lockList();
        List<Category> inGroup = categories.findAllByCategoryGroupOrderBySortOrder(group);
        List<Long> currentIds = inGroup.stream().map(Category::getId).sorted().toList();
        if (!categoryIds.stream().sorted().toList().equals(currentIds)) {
            throw new BusinessException(CatalogErrorCode.CATEGORY_ORDER_INVALID);
        }
        inGroup.forEach(category -> category.changeOrder(categoryIds.indexOf(category.getId())));
    }

    /** 상품을 저장할 때도 카테고리 행을 잠그므로, 확인한 뒤에 상품이 생기지 않는다. */
    @Transactional
    public void delete(long categoryId) {
        Category category = lockCategory(categoryId);
        if (categories.isUsedByProduct(categoryId)) {
            throw new BusinessException(CatalogErrorCode.CATEGORY_IN_USE);
        }
        categories.delete(category);
    }

    private int nextSortOrder(CategoryGroup group) {
        List<Category> inGroup = categories.findAllByCategoryGroupOrderBySortOrder(group);
        return inGroup.isEmpty() ? 0 : inGroup.getLast().getSortOrder() + 1;
    }

    private Category save(Category category) {
        try {
            return categories.saveAndFlush(category);
        } catch (DataIntegrityViolationException exception) {
            if (ConstraintViolations.isViolationOf(exception, NAME_UNIQUE_KEY)) {
                throw new BusinessException(CatalogErrorCode.CATEGORY_NAME_DUPLICATED);
            }
            throw exception;
        }
    }

    private Category lockCategory(long categoryId) {
        categories.lockList();
        return categories.findByIdForUpdate(categoryId)
                .orElseThrow(() -> new BusinessException(CatalogErrorCode.CATEGORY_NOT_FOUND));
    }
}
