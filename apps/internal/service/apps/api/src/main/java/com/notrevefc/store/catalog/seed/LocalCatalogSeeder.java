package com.notrevefc.store.catalog.seed;

import java.awt.Color;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.notrevefc.store.catalog.application.BadgeService;
import com.notrevefc.store.catalog.application.CategoryService;
import com.notrevefc.store.catalog.application.PlayerService;
import com.notrevefc.store.catalog.application.ProductAdminService;
import com.notrevefc.store.catalog.application.ProductAdminService.AdminVariant;
import com.notrevefc.store.catalog.application.ProductImageService;
import com.notrevefc.store.catalog.domain.Audience;
import com.notrevefc.store.catalog.domain.Badge;
import com.notrevefc.store.catalog.domain.CategoryGroup;
import com.notrevefc.store.catalog.domain.KitType;
import com.notrevefc.store.catalog.domain.Player;
import com.notrevefc.store.catalog.domain.ProductDetails;
import com.notrevefc.store.catalog.domain.ProductRepository;
import com.notrevefc.store.catalog.domain.ProductStatus;
import com.notrevefc.store.catalog.domain.ProductType;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.inventory.Inventory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** 로컬에서 바로 둘러볼 수 있는 예시 상품을 만든다. 관리자 API와 같은 서비스를 거쳐 업무 규칙과 이력을 그대로 지킨다. */
@Component
@Profile("local")
public class LocalCatalogSeeder implements ApplicationRunner {

    private static final String SEASON = "2026-27";
    private static final String RANGE = " from the official Notreve FC range.";
    private static final int MARKING_PRICE = 1_500;
    private static final int STOCK = 50;

    private static final Set<Size> ADULT_SIZES = Set.of(Size.S, Size.M, Size.L, Size.XL, Size.XXL);
    private static final Set<Size> KIDS_SIZES = Set.of(Size.AGE_7_8, Size.AGE_9_10, Size.AGE_11_12, Size.AGE_13_14);
    private static final Set<Size> ONE_SIZE = Set.of(Size.ONE_SIZE);

    private static final Color GREEN = new Color(0x14532D);
    private static final Color CREAM = new Color(0xF5E9C8);
    private static final Color ORANGE = new Color(0xEA580C);
    private static final Color PURPLE = new Color(0x6B21A8);
    private static final Color CHARCOAL = new Color(0x27272A);

    /** 2026-27 시즌 Notreve 선수. */
    private static final Map<Integer, String> PLAYERS = Map.ofEntries(
            Map.entry(1, "PICKFORD"), Map.entry(2, "MAITLAND-NILES"), Map.entry(4, "BRANTHWAITE"),
            Map.entry(5, "KEANE"), Map.entry(6, "TARKOWSKI"), Map.entry(8, "DEWSBURY-HALL"),
            Map.entry(10, "GREALISH"), Map.entry(11, "BARRY"), Map.entry(15, "O'BRIEN"),
            Map.entry(16, "MYKOLENKO"), Map.entry(22, "JOHNSON"));

    /** 화면에 나오는 순서다. */
    private static final List<Map.Entry<String, Integer>> BADGES = List.of(
            Map.entry("Reimerp League Player", 700), Map.entry("RL Player And No Room For Racism", 1_200));

    private final ProductRepository products;
    private final ProductAdminService productAdminService;
    private final ProductImageService productImageService;
    private final CategoryService categoryService;
    private final PlayerService playerService;
    private final BadgeService badgeService;
    private final Inventory inventory;
    private final SamplePhotos photos;

    LocalCatalogSeeder(ProductRepository products, ProductAdminService productAdminService,
            ProductImageService productImageService, CategoryService categoryService, PlayerService playerService,
            BadgeService badgeService, Inventory inventory,
            @Value("${store.sample-images.directory}") String photoDirectory) {
        this.products = products;
        this.productAdminService = productAdminService;
        this.productImageService = productImageService;
        this.categoryService = categoryService;
        this.playerService = playerService;
        this.badgeService = badgeService;
        this.inventory = inventory;
        this.photos = new SamplePhotos(Path.of(photoDirectory));
    }

    /** 중간에 실패하면 일부만 남지 않도록 한 트랜잭션에서 만든다. */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (products.count() > 0) {
            return;
        }
        addMissingPlayers();
        Set<Long> badgeIds = addMissingBadges();
        // 대표 상품이 최신순 목록의 앞에 오도록 거꾸로 등록한다.
        samples().reversed().forEach(sample -> create(sample, badgeIds));
    }

    private void addMissingPlayers() {
        Set<Integer> usedNumbers = playerService.list().stream().map(Player::getNumber).collect(Collectors.toSet());
        PLAYERS.forEach((number, name) -> {
            if (!usedNumbers.contains(number)) {
                playerService.add(name, number);
            }
        });
    }

    /** @return 예시 유니폼에 연결할 배지의 ID */
    private Set<Long> addMissingBadges() {
        Map<String, Long> existing = badgeService.list().stream()
                .collect(Collectors.toMap(Badge::getName, Badge::getId));
        Set<Long> badgeIds = new HashSet<>();
        for (Map.Entry<String, Integer> badge : BADGES) {
            Long existingId = existing.get(badge.getKey());
            badgeIds.add(existingId != null ? existingId
                    : badgeService.add(badge.getKey(), badge.getValue()).getId());
        }
        return badgeIds;
    }

    /** 관리자가 이름을 바꿨거나 지웠으면 다시 만든다. */
    private long categoryId(CategoryGroup group, String name, ProductType type) {
        return categoryService.list().stream()
                .filter(category -> category.getGroup() == group && category.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(() -> categoryService.add(group, name, type))
                .getId();
    }

    private void create(Sample sample, Set<Long> badgeIds) {
        long productId = productAdminService.create(sample.details(), sample.sizes());
        sample.images().forEach(image -> productImageService.add(productId, image));
        if (sample.details().markingPrice() != null) {
            productAdminService.changeBadges(productId, badgeIds);
        }
        for (AdminVariant variant : productAdminService.get(productId).variants()) {
            if (!sample.soldOutSizes().contains(variant.size())) {
                inventory.receive(variant.id(), STOCK, "Sample data", null);
            }
        }
        if (sample.status() != ProductStatus.DRAFT) {
            productAdminService.changeStatus(productId, ProductStatus.ON_SALE);
        }
        if (sample.status() == ProductStatus.STOPPED) {
            productAdminService.changeStatus(productId, ProductStatus.STOPPED);
        }
    }

    private List<Sample> samples() {
        long kitShirts = categoryId(CategoryGroup.KITS, "Shirts", ProductType.KIT_SHIRT);
        long trainingTops = categoryId(CategoryGroup.TRAINING, "Tops", ProductType.GENERAL);
        long retroShirts = categoryId(CategoryGroup.RETRO, "Shirts", ProductType.GENERAL);
        long scarves = categoryId(CategoryGroup.ACCESSORIES, "Scarves & Gloves", ProductType.GENERAL);
        long mugs = categoryId(CategoryGroup.ACCESSORIES, "Mugs & Glassware", ProductType.GENERAL);
        List<Sample> samples = new ArrayList<>(List.of(
                shirt("Home Replica Shirt", 8_000, 4_000, KitType.HOME, GREEN, CREAM),
                shirt("Away Replica Shirt", 8_000, null, KitType.AWAY, CREAM, GREEN).soldOut(Set.of(Size.S, Size.M)),
                shirt("Third Replica Shirt", 8_000, 5_600, KitType.THIRD, PURPLE, CREAM),
                shirt("Goalkeeper Shirt", 8_500, null, KitType.GOALKEEPER, ORANGE, CHARCOAL),
                shorts(KitType.HOME, CREAM, GREEN),
                shorts(KitType.AWAY, GREEN, CREAM).soldOut(ADULT_SIZES),
                shorts(KitType.THIRD, PURPLE, CREAM),
                shorts(KitType.GOALKEEPER, ORANGE, CHARCOAL),
                socks(KitType.HOME, GREEN, CREAM),
                socks(KitType.AWAY, CREAM, GREEN),
                socks(KitType.THIRD, PURPLE, CREAM),
                socks(KitType.GOALKEEPER, ORANGE, CHARCOAL)));
        samples.addAll(List.of(
                kit("Home Replica Shirt - Womens", 8_000, null, KitType.HOME, MARKING_PRICE, kitShirts,
                        Audience.WOMEN, ADULT_SIZES, List.of(SampleImage.SHIRT.draw(GREEN, CREAM))),
                kit("Home Replica Shirt - Kids", 6_500, null, KitType.HOME, MARKING_PRICE, kitShirts,
                        Audience.KIDS, KIDS_SIZES, List.of(SampleImage.SHIRT.draw(GREEN, CREAM))),
                item("Training T-Shirt", 3_500, null, trainingTops, Audience.MEN, ADULT_SIZES,
                        SampleImage.SHIRT.draw(CHARCOAL, ORANGE)),
                item("Training T-Shirt - Womens", 3_500, null, trainingTops, Audience.WOMEN, ADULT_SIZES,
                        SampleImage.SHIRT.draw(PURPLE, ORANGE)).status(ProductStatus.STOPPED),
                item("1986 Retro Home Shirt", 4_500, null, retroShirts, Audience.MEN, ADULT_SIZES,
                        SampleImage.SHIRT.draw(GREEN, ORANGE)).soldOut(ADULT_SIZES),
                item("Classic Scarf", 1_500, null, scarves, null, ONE_SIZE,
                        SampleImage.SCARF.draw(GREEN, CREAM)),
                item("2025-26 Training T-Shirt", 3_000, 1_500, trainingTops, Audience.MEN, ADULT_SIZES,
                        SampleImage.SHIRT.draw(ORANGE, CREAM)).clearance(),
                item("Club Mug", 1_200, null, mugs, null, ONE_SIZE,
                        SampleImage.MUG.draw(GREEN, ORANGE)).status(ProductStatus.DRAFT)));
        samples.addAll(itemsForEachMenu());
        return samples;
    }

    /** 메뉴마다 다른 필터를 볼 수 있게 여러 카테고리에 나눈 상품 */
    private List<Sample> itemsForEachMenu() {
        long trainingJackets = categoryId(CategoryGroup.TRAINING, "Jackets", ProductType.GENERAL);
        long trainingBottoms = categoryId(CategoryGroup.TRAINING, "Trousers & Shorts", ProductType.GENERAL);
        long retroClothing = categoryId(CategoryGroup.RETRO, "Clothing", ProductType.GENERAL);
        long tShirts = categoryId(CategoryGroup.CLOTHING, "T-Shirts", ProductType.GENERAL);
        long hoodies = categoryId(CategoryGroup.CLOTHING, "Hoodies & Sweatshirts", ProductType.GENERAL);
        long headwear = categoryId(CategoryGroup.ACCESSORIES, "Headwear", ProductType.GENERAL);
        long bags = categoryId(CategoryGroup.ACCESSORIES, "Bags & Wallets", ProductType.GENERAL);
        long footballs = categoryId(CategoryGroup.ACCESSORIES, "Footballs & Equipment", ProductType.GENERAL);
        long souvenirs = categoryId(CategoryGroup.ACCESSORIES, "Souvenirs", ProductType.GENERAL);
        return List.of(
                item("Training Jacket", 6_000, null, trainingJackets, Audience.MEN, ADULT_SIZES,
                        SampleImage.JACKET.draw(CHARCOAL, ORANGE)),
                item("Training Shorts - Kids", 2_200, null, trainingBottoms, Audience.KIDS, KIDS_SIZES,
                        SampleImage.SHORTS.draw(CHARCOAL, ORANGE)),
                item("1986 Retro Track Jacket", 5_500, null, retroClothing, Audience.MEN, ADULT_SIZES,
                        SampleImage.JACKET.draw(GREEN, ORANGE)),
                item("Crest T-Shirt - Womens", 2_500, null, tShirts, Audience.WOMEN, ADULT_SIZES,
                        SampleImage.SHIRT.draw(CREAM, PURPLE)),
                item("Crest Hoodie", 5_000, null, hoodies, Audience.MEN, ADULT_SIZES,
                        SampleImage.HOODIE.draw(GREEN, CREAM)),
                item("Crest Hoodie - Kids", 3_800, null, hoodies, Audience.KIDS, KIDS_SIZES,
                        SampleImage.HOODIE.draw(PURPLE, CREAM)),
                item("Crest Beanie", 1_500, null, headwear, null, ONE_SIZE,
                        SampleImage.BEANIE.draw(GREEN, CREAM)),
                item("Crest Backpack", 3_000, null, bags, null, ONE_SIZE,
                        SampleImage.BACKPACK.draw(CHARCOAL, ORANGE)),
                item("Crest Football", 1_800, null, footballs, null, ONE_SIZE,
                        SampleImage.BALL.draw(CREAM, GREEN)),
                item("Crest Keyring", 500, null, souvenirs, null, ONE_SIZE,
                        SampleImage.KEYRING.draw(GREEN, ORANGE)));
    }

    private Sample shirt(String name, int price, Integer salePrice, KitType type, Color color, Color trim) {
        return kit(name, price, salePrice, type, MARKING_PRICE,
                categoryId(CategoryGroup.KITS, "Shirts", ProductType.KIT_SHIRT), Audience.MEN, ADULT_SIZES,
                photosOr(type, "shirt", SampleImage.SHIRT.draw(color, trim)));
    }

    private Sample shorts(KitType type, Color color, Color trim) {
        return kit(label(type) + " Shorts", 3_500, null, type, null,
                categoryId(CategoryGroup.KITS, "Shorts", ProductType.KIT_OTHER), Audience.MEN, ADULT_SIZES,
                photosOr(type, "shorts", SampleImage.SHORTS.draw(color, trim)));
    }

    private Sample socks(KitType type, Color color, Color trim) {
        return kit(label(type) + " Socks", 1_500, null, type, null,
                categoryId(CategoryGroup.KITS, "Socks", ProductType.KIT_OTHER), Audience.MEN, ONE_SIZE,
                photosOr(type, "socks", SampleImage.SOCKS.draw(color, trim)));
    }

    private List<byte[]> photosOr(KitType type, String item, byte[] drawing) {
        List<byte[]> images = photos.of(type.name().toLowerCase(Locale.ROOT) + "-" + item);
        return images.isEmpty() ? List.of(drawing) : images;
    }

    private static String label(KitType type) {
        return type.name().charAt(0) + type.name().substring(1).toLowerCase(Locale.ROOT);
    }

    private static Sample kit(String name, int price, Integer salePrice, KitType type, Integer markingPrice,
            long categoryId, Audience audience, Set<Size> sizes, List<byte[]> images) {
        String fullName = SEASON + " " + name;
        String customisable = markingPrice == null ? "" : " Add a name, number and sleeve badge.";
        return new Sample(
                new ProductDetails(fullName, fullName + RANGE + customisable, price, salePrice,
                        categoryId, audience, false, SEASON, type, markingPrice),
                sizes, Set.of(), ProductStatus.ON_SALE, images);
    }

    private static Sample item(String name, int price, Integer salePrice, long categoryId, Audience audience,
            Set<Size> sizes, byte[] image) {
        return new Sample(
                new ProductDetails(name, name + RANGE, price, salePrice, categoryId, audience, false, null, null,
                        null),
                sizes, Set.of(), ProductStatus.ON_SALE, List.of(image));
    }

    private record Sample(ProductDetails details, Set<Size> sizes, Set<Size> soldOutSizes, ProductStatus status,
            List<byte[]> images) {

        private Sample soldOut(Set<Size> soldOutSizes) {
            return new Sample(details, sizes, soldOutSizes, status, images);
        }

        private Sample clearance() {
            return new Sample(new ProductDetails(details.name(), details.description(), details.price(),
                    details.salePrice(), details.categoryId(), details.audience(), true, details.season(),
                    details.kitType(), details.markingPrice()), sizes, soldOutSizes, status, images);
        }

        private Sample status(ProductStatus status) {
            return new Sample(details, sizes, soldOutSizes, status, images);
        }
    }
}
