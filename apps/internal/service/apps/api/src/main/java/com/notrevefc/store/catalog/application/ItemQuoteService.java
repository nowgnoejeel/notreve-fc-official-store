package com.notrevefc.store.catalog.application;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.notrevefc.store.catalog.ItemQuote;
import com.notrevefc.store.catalog.ItemSelection;
import com.notrevefc.store.catalog.Marking;
import com.notrevefc.store.catalog.MarkingChoice;
import com.notrevefc.store.catalog.domain.Badge;
import com.notrevefc.store.catalog.domain.BadgeRepository;
import com.notrevefc.store.catalog.domain.CatalogErrorCode;
import com.notrevefc.store.catalog.domain.Player;
import com.notrevefc.store.catalog.domain.PlayerRepository;
import com.notrevefc.store.catalog.domain.Product;
import com.notrevefc.store.catalog.domain.ProductImage;
import com.notrevefc.store.catalog.domain.ProductRepository;
import com.notrevefc.store.catalog.domain.ProductStatus;
import com.notrevefc.store.catalog.domain.ProductVariant;
import com.notrevefc.store.catalog.image.ImageStorage;
import com.notrevefc.store.common.BusinessException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 고객이 고른 구성을 확인하고 현재 금액을 계산한다. */
@Service
public class ItemQuoteService {

    private final ProductRepository products;
    private final PlayerRepository players;
    private final BadgeRepository badges;

    ItemQuoteService(ProductRepository products, PlayerRepository players, BadgeRepository badges) {
        this.products = products;
        this.players = players;
        this.badges = badges;
    }

    /** 판매 중이 아닌 상품은 존재 여부를 알리지 않고 없는 상품으로 다룬다. */
    @Transactional(readOnly = true)
    public ItemSelection select(long variantId, MarkingChoice marking, Long badgeId) {
        Product product = products.findVariantsWithProduct(List.of(variantId)).stream()
                .map(ProductVariant::getProduct)
                .filter(candidate -> candidate.getStatus() == ProductStatus.ON_SALE)
                .findFirst()
                .orElseThrow(() -> new BusinessException(CatalogErrorCode.VARIANT_NOT_FOUND));
        if (marking != null && product.getMarkingPrice() == null) {
            throw new BusinessException(CatalogErrorCode.MARKING_NOT_AVAILABLE);
        }
        if (badgeId != null && !hasBadge(product, badgeId)) {
            throw new BusinessException(CatalogErrorCode.BADGE_NOT_AVAILABLE);
        }
        return new ItemSelection(variantId, marking == null ? null : toMarking(marking), badgeId);
    }

    private Marking toMarking(MarkingChoice choice) {
        if (choice.playerId() == null) {
            return new Marking(null, choice.name(), choice.number());
        }
        Player player = players.findById(choice.playerId())
                .orElseThrow(() -> new BusinessException(CatalogErrorCode.PLAYER_NOT_FOUND));
        return new Marking(player.getId(), player.getName(), player.getNumber());
    }

    /** 항목마다 조회하지 않고 한 번에 가져온다. */
    @Transactional(readOnly = true)
    public List<ItemQuote> quote(List<ItemSelection> selections) {
        if (selections.isEmpty()) {
            return List.of();
        }
        Map<Long, ProductVariant> variants = products
                .findVariantsWithProduct(selections.stream().map(ItemSelection::variantId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(ProductVariant::getId, Function.identity()));
        Map<Long, String> imageUrls = imageUrls(
                variants.values().stream().map(ProductVariant::getProductId).distinct().toList());
        Map<Long, Player> playersById = findAll(players, Player::getId, selections.stream()
                .map(ItemSelection::marking).filter(Objects::nonNull).map(Marking::playerId));
        Map<Long, Badge> badgesById = findAll(badges, Badge::getId, selections.stream().map(ItemSelection::badgeId));
        return selections.stream()
                .map(selection -> {
                    Product product = variants.get(selection.variantId()).getProduct();
                    Marking marking = selection.marking();
                    Badge badge = badgesById.get(selection.badgeId());
                    boolean onSale = product.getStatus() == ProductStatus.ON_SALE
                            && (marking == null || isAvailable(marking, product, playersById))
                            && (selection.badgeId() == null || hasBadge(product, selection.badgeId()));
                    return new ItemQuote(product.getId(), product.getName(),
                            imageUrls.get(product.getId()),
                            variants.get(selection.variantId()).getSize().name(),
                            product.getPrice(), product.getSalePrice(),
                            marking == null || product.getMarkingPrice() == null ? 0 : product.getMarkingPrice(),
                            badge == null ? null : badge.getName(), badge == null ? 0 : badge.getPrice(), onSale);
                })
                .toList();
    }

    /** 고객이 본 것과 다른 이름이나 번호를 인쇄하지 않도록, 고른 뒤 선수 정보가 바뀌었으면 쓸 수 없다. */
    private static boolean isAvailable(Marking marking, Product product, Map<Long, Player> playersById) {
        if (product.getMarkingPrice() == null) {
            return false;
        }
        if (marking.playerId() == null) {
            return true;
        }
        Player player = playersById.get(marking.playerId());
        return player != null && player.getName().equals(marking.name()) && player.getNumber() == marking.number();
    }

    private static boolean hasBadge(Product product, long badgeId) {
        return product.getBadges().stream().anyMatch(badge -> badge.getId() == badgeId);
    }

    /** 상품 ID별 대표 사진의 주소. 사진이 없는 상품은 담지 않는다. */
    @Transactional(readOnly = true)
    public Map<Long, String> imageUrls(Collection<Long> productIds) {
        return products.findImages(productIds).stream()
                .collect(Collectors.toMap(ProductImage::getProductId,
                        image -> ImageStorage.urlOf(image.getFileName()), (first, next) -> first));
    }

    /** @param ids {@code null}과 중복이 있을 수 있다. */
    private static <T> Map<Long, T> findAll(JpaRepository<T, Long> repository, Function<T, Long> id,
            Stream<Long> ids) {
        return repository.findAllById(ids.filter(Objects::nonNull).distinct().toList()).stream()
                .collect(Collectors.toMap(id, Function.identity()));
    }
}
