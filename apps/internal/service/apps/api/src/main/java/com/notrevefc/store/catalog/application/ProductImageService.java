package com.notrevefc.store.catalog.application;

import java.util.List;

import com.notrevefc.store.catalog.domain.CatalogErrorCode;
import com.notrevefc.store.catalog.domain.Product;
import com.notrevefc.store.catalog.domain.ProductImage;
import com.notrevefc.store.catalog.domain.ProductRepository;
import com.notrevefc.store.catalog.image.ImageStorage;
import com.notrevefc.store.common.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 파일을 먼저 저장하고 나중에 지워, 없는 파일을 가리키는 상품이 생기지 않게 한다.
 * 처리하는 중에 서버가 멈추면 쓰지 않는 파일이 남을 수 있다.
 */
@Service
public class ProductImageService {

    private final ProductRepository products;
    private final ImageStorage storage;

    ProductImageService(ProductRepository products, ImageStorage storage) {
        this.products = products;
        this.storage = storage;
    }

    @Transactional
    public ProductImage add(long productId, byte[] content) {
        String fileName = storage.store(content);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    storage.delete(fileName);
                }
            }
        });
        ProductImage image = lockProduct(productId).addImage(fileName);
        products.flush();
        return image;
    }

    @Transactional
    public void delete(long productId, long imageId) {
        String fileName = lockProduct(productId).removeImage(imageId);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) {
                    storage.delete(fileName);
                }
            }
        });
    }

    /** @param imageIds 상품의 모든 이미지를 보여줄 순서대로 나열한 ID */
    @Transactional
    public void changeOrder(long productId, List<Long> imageIds) {
        lockProduct(productId).changeImageOrder(imageIds);
    }

    private Product lockProduct(long productId) {
        return products.findByIdForUpdate(productId)
                .orElseThrow(() -> new BusinessException(CatalogErrorCode.PRODUCT_NOT_FOUND));
    }
}
