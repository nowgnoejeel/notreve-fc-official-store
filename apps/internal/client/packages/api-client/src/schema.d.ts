// 생성 파일이다. 고치지 말고 npm run api:generate를 실행한다.
export interface paths {
    "/api/members/me/addresses/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["change"];
        post?: never;
        delete: operations["delete"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/members/me/addresses/{id}/default": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["changeDefault"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/cart/items/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["changeQuantity"];
        post?: never;
        delete: operations["delete_1"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/products/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get"];
        put: operations["change_1"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/products/{id}/status": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["changeStatus"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/products/{id}/images/order": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["changeImageOrder"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/products/{id}/badges": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["changeBadges"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/players/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["change_2"];
        post?: never;
        delete: operations["delete_2"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/categories/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["change_3"];
        post?: never;
        delete: operations["delete_3"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/categories/order": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["changeOrder"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/badges/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["change_4"];
        post?: never;
        delete: operations["delete_4"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/payments/notifications": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["receive"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/orders": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["list"];
        put?: never;
        post: operations["create"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/orders/{orderNumber}/payment": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["pay"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/orders/{orderNumber}/cancel": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["cancel"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/members": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["signUp"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/members/me/addresses": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["list_1"];
        put?: never;
        post: operations["add"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/cart/items": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["add_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/login": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["login"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/stocks/{variantId}/receipts": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["receive_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/stocks/{variantId}/adjustments": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["adjust"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/products": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["list_2"];
        put?: never;
        post: operations["create_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/products/{id}/variants": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["addSize"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/products/{id}/images": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["addImage"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/players": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["list_3"];
        put?: never;
        post: operations["add_2"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/payment-reviews/{id}/retry-refund": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["retryRefund"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/payment-reviews/{id}/resolve": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["resolve"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/orders/{orderNumber}/start-marking": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["startMarking"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/orders/{orderNumber}/ship": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["ship"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/orders/{orderNumber}/prepare": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["prepare"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/orders/{orderNumber}/deliver": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["deliver"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/orders/{orderNumber}/cancel": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["cancel_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/categories": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["list_4"];
        put?: never;
        post: operations["add_3"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/badges": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["list_5"];
        put?: never;
        post: operations["add_4"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/products": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["list_6"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/products/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_1"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/products/filters": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["filters"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/orders/{orderNumber}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_2"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/members/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["me"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/checkout": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_3"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/cart": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_4"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/stocks": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["list_7"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/stocks/{variantId}/changes": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["changes"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/payment-reviews": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["list_8"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/orders": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["list_9"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/orders/{orderNumber}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_5"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/products/{id}/images/{imageId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        delete: operations["deleteImage"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
}
export type webhooks = Record<string, never>;
export interface components {
    schemas: {
        AddressRequest: {
            recipient: string;
            phone: string;
            countryCode?: string;
            address1: string;
            address2?: string;
            city: string;
            state?: string;
            postalCode?: string;
        };
        AddressResponse: {
            /** Format: int64 */
            id: number;
            recipient: string;
            phone: string;
            countryCode: string;
            address1: string;
            address2: string | null;
            city: string;
            state: string | null;
            postalCode: string | null;
            isDefault: boolean;
        };
        QuantityRequest: {
            /** Format: int32 */
            quantity: number;
        };
        CartBadgeResponse: {
            /** Format: int64 */
            id: number;
            name: string | null;
            /** Format: int32 */
            price: number;
        };
        CartItemResponse: {
            /** Format: int64 */
            id: number;
            /** Format: int64 */
            productId: number;
            productName: string;
            imageUrl: string | null;
            /** Format: int64 */
            variantId: number;
            size: string;
            /** Format: int32 */
            price: number;
            /** Format: int32 */
            salePrice: number | null;
            marking: components["schemas"]["CartMarkingResponse"] | null;
            badge: components["schemas"]["CartBadgeResponse"] | null;
            /** Format: int32 */
            quantity: number;
            /** Format: int32 */
            amount: number;
            onSale: boolean;
        };
        CartMarkingResponse: {
            /** Format: int64 */
            playerId: number | null;
            name: string;
            /** Format: int32 */
            number: number;
            /** Format: int32 */
            price: number;
        };
        CartResponse: {
            items: components["schemas"]["CartItemResponse"][];
            /** Format: int32 */
            itemsAmount: number;
        };
        ProductRequest: {
            name: string;
            description: string;
            /** Format: int32 */
            price: number;
            /** Format: int32 */
            salePrice?: number;
            /** Format: int64 */
            categoryId: number;
            /** @enum {string} */
            audience?: "MEN" | "WOMEN" | "KIDS";
            clearance: boolean;
            season?: string;
            /** @enum {string} */
            kitType?: "HOME" | "AWAY" | "THIRD" | "GOALKEEPER";
            /** Format: int32 */
            markingPrice?: number;
            sizes?: ("XS" | "S" | "M" | "L" | "XL" | "XXL" | "XXXL" | "XXXXL" | "XXXXXL" | "AGE_7_8" | "AGE_9_10" | "AGE_11_12" | "AGE_13_14" | "ONE_SIZE")[];
        };
        AdminCategoryResponse: {
            /** Format: int64 */
            id: number;
            /** @enum {string} */
            group: "KITS" | "TRAINING" | "CLOTHING" | "RETRO" | "ACCESSORIES";
            name: string;
            /** @enum {string} */
            productType: "KIT_SHIRT" | "KIT_OTHER" | "GENERAL";
        };
        AdminProductResponse: {
            /** Format: int64 */
            id: number;
            /** @enum {string} */
            status: "DRAFT" | "ON_SALE" | "STOPPED";
            name: string;
            description: string;
            /** Format: int32 */
            price: number;
            /** Format: int32 */
            salePrice: number | null;
            category: components["schemas"]["AdminCategoryResponse"];
            /** @enum {string|null} */
            audience: "MEN" | "WOMEN" | "KIDS" | null;
            clearance: boolean;
            season: string | null;
            /** @enum {string|null} */
            kitType: "HOME" | "AWAY" | "THIRD" | "GOALKEEPER" | null;
            /** Format: int32 */
            markingPrice: number | null;
            variants: components["schemas"]["VariantResponse"][];
            images: components["schemas"]["ImageResponse"][];
            badges: components["schemas"]["ProductBadgeResponse"][];
            /** Format: date-time */
            createdAt: string;
        };
        ImageResponse: {
            /** Format: int64 */
            id: number;
            url: string;
        };
        ProductBadgeResponse: {
            /** Format: int64 */
            id: number;
            name: string;
            /** Format: int32 */
            price: number;
        };
        VariantResponse: {
            /** Format: int64 */
            id: number;
            /** @enum {string} */
            size: "XS" | "S" | "M" | "L" | "XL" | "XXL" | "XXXL" | "XXXXL" | "XXXXXL" | "AGE_7_8" | "AGE_9_10" | "AGE_11_12" | "AGE_13_14" | "ONE_SIZE";
            /** Format: int32 */
            onHand: number;
            /** Format: int32 */
            reserved: number;
            /** Format: int32 */
            available: number;
        };
        StatusRequest: {
            /** @enum {string} */
            status: "DRAFT" | "ON_SALE" | "STOPPED";
        };
        ImageOrderRequest: {
            imageIds: number[];
        };
        BadgesRequest: {
            badgeIds: number[];
        };
        PlayerChangeRequest: {
            name: string;
            /** Format: int32 */
            number: number;
        };
        PlayerResponse: {
            /** Format: int64 */
            id: number;
            name: string;
            /** Format: int32 */
            number: number;
        };
        CategoryChangeRequest: {
            /** @enum {string} */
            group: "KITS" | "TRAINING" | "CLOTHING" | "RETRO" | "ACCESSORIES";
            name: string;
        };
        CategoryOrderRequest: {
            /** @enum {string} */
            group: "KITS" | "TRAINING" | "CLOTHING" | "RETRO" | "ACCESSORIES";
            categoryIds: number[];
        };
        BadgeChangeRequest: {
            name: string;
            /** Format: int32 */
            price: number;
        };
        BadgeResponse: {
            /** Format: int64 */
            id: number;
            name: string;
            /** Format: int32 */
            price: number;
        };
        OrderRequest: {
            /** Format: int64 */
            addressId: number;
            /** Format: int32 */
            expectedTotal: number;
            customisationAgreed?: boolean;
        };
        AddressDetails: {
            recipient: string;
            phone: string;
            countryCode: string;
            address1: string;
            address2: string | null;
            city: string;
            state: string | null;
            postalCode: string | null;
        };
        OrderBadgeResponse: {
            name: string | null;
            /** Format: int32 */
            price: number;
        };
        OrderItemResponse: {
            /** Format: int64 */
            productId: number;
            productName: string;
            imageUrl: string | null;
            size: string;
            /** Format: int32 */
            unitPrice: number;
            marking: components["schemas"]["OrderMarkingResponse"] | null;
            badge: components["schemas"]["OrderBadgeResponse"] | null;
            /** Format: int32 */
            quantity: number;
            /** Format: int32 */
            amount: number;
        };
        OrderMarkingResponse: {
            name: string;
            /** Format: int32 */
            number: number;
            /** Format: int32 */
            price: number;
        };
        OrderResponse: {
            orderNumber: string;
            /** @enum {string} */
            status: "PENDING_PAYMENT" | "PAYMENT_CONFIRMING" | "PAID" | "PREPARING" | "MARKING" | "SHIPPED" | "DELIVERED" | "PAYMENT_FAILED" | "CANCELLED" | "EXPIRED";
            items: components["schemas"]["OrderItemResponse"][];
            /** Format: int32 */
            itemsAmount: number;
            /** Format: int32 */
            shippingFee: number;
            /** Format: int32 */
            totalAmount: number;
            address: components["schemas"]["AddressDetails"];
            /** Format: date-time */
            expiresAt: string;
            /** Format: date-time */
            createdAt: string;
        };
        PaymentRequest: {
            cardToken: string;
        };
        SignUpRequest: {
            /** Format: email */
            email: string;
            password: string;
            name: string;
        };
        SignUpResponse: {
            /** Format: int64 */
            id: number;
            email: string;
            name: string;
        };
        CartItemAddRequest: {
            /** Format: int64 */
            variantId: number;
            /** Format: int32 */
            quantity: number;
            marking?: components["schemas"]["MarkingChoice"];
            /** Format: int64 */
            badgeId?: number;
        };
        MarkingChoice: {
            /** Format: int64 */
            playerId?: number;
            name?: string;
            /** Format: int32 */
            number?: number;
        };
        LoginRequest: {
            email: string;
            password: string;
        };
        MemberResponse: {
            /** Format: int64 */
            id: number;
            email: string;
            name: string;
            /** @enum {string} */
            role: "CUSTOMER" | "ADMIN";
        };
        ReceiptRequest: {
            /** Format: int32 */
            quantity: number;
            reason: string;
        };
        StockResponse: {
            /** Format: int32 */
            onHand: number;
            /** Format: int32 */
            reserved: number;
            /** Format: int32 */
            available: number;
        };
        AdjustmentRequest: {
            /** Format: int32 */
            quantity: number;
            reason: string;
        };
        SizeRequest: {
            /** @enum {string} */
            size: "XS" | "S" | "M" | "L" | "XL" | "XXL" | "XXXL" | "XXXXL" | "XXXXXL" | "AGE_7_8" | "AGE_9_10" | "AGE_11_12" | "AGE_13_14" | "ONE_SIZE";
        };
        PlayerAddRequest: {
            name: string;
            /** Format: int32 */
            number: number;
        };
        ResolveReviewRequest: {
            note: string;
        };
        ShipOrderRequest: {
            carrier: string;
            trackingNumber: string;
        };
        AdminCancelOrderRequest: {
            reason: string;
            restock: boolean;
        };
        CategoryAddRequest: {
            /** @enum {string} */
            group: "KITS" | "TRAINING" | "CLOTHING" | "RETRO" | "ACCESSORIES";
            name: string;
            /** @enum {string} */
            productType: "KIT_SHIRT" | "KIT_OTHER" | "GENERAL";
        };
        BadgeAddRequest: {
            name: string;
            /** Format: int32 */
            price: number;
        };
        ListedProductResponse: {
            /** Format: int64 */
            id: number;
            name: string;
            /** Format: int32 */
            price: number;
            /** Format: int32 */
            salePrice: number | null;
            imageUrl: string;
            soldOut: boolean;
        };
        PageResponseListedProductResponse: {
            items: components["schemas"]["ListedProductResponse"][];
            /** Format: int32 */
            page: number;
            /** Format: int32 */
            pageSize: number;
            /** Format: int64 */
            totalCount: number;
        };
        BadgeOptionResponse: {
            /** Format: int64 */
            id: number;
            name: string;
            /** Format: int32 */
            price: number;
        };
        CategoryOptionResponse: {
            /** Format: int64 */
            id: number;
            /** @enum {string} */
            group: "KITS" | "TRAINING" | "CLOTHING" | "RETRO" | "ACCESSORIES";
            name: string;
        };
        MarkingOptionResponse: {
            /** Format: int32 */
            price: number;
            players: components["schemas"]["PlayerOptionResponse"][];
        };
        PlayerOptionResponse: {
            /** Format: int64 */
            id: number;
            name: string;
            /** Format: int32 */
            number: number;
        };
        ProductResponse: {
            /** Format: int64 */
            id: number;
            name: string;
            description: string;
            /** Format: int32 */
            price: number;
            /** Format: int32 */
            salePrice: number | null;
            category: components["schemas"]["CategoryOptionResponse"];
            season: string | null;
            /** @enum {string|null} */
            kitType: "HOME" | "AWAY" | "THIRD" | "GOALKEEPER" | null;
            images: string[];
            variants: components["schemas"]["SizeResponse"][];
            marking: components["schemas"]["MarkingOptionResponse"] | null;
            badges: components["schemas"]["BadgeOptionResponse"][];
        };
        SizeResponse: {
            /** Format: int64 */
            id: number;
            /** @enum {string} */
            size: "XS" | "S" | "M" | "L" | "XL" | "XXL" | "XXXL" | "XXXXL" | "XXXXXL" | "AGE_7_8" | "AGE_9_10" | "AGE_11_12" | "AGE_13_14" | "ONE_SIZE";
            soldOut: boolean;
        };
        ProductFiltersResponse: {
            categories: components["schemas"]["CategoryOptionResponse"][];
            audiences: ("MEN" | "WOMEN" | "KIDS")[];
            clearance: boolean;
            kitTypes: ("HOME" | "AWAY" | "THIRD" | "GOALKEEPER")[];
            sizes: ("XS" | "S" | "M" | "L" | "XL" | "XXL" | "XXXL" | "XXXXL" | "XXXXXL" | "AGE_7_8" | "AGE_9_10" | "AGE_11_12" | "AGE_13_14" | "ONE_SIZE")[];
        };
        OrderSummaryResponse: {
            orderNumber: string;
            /** @enum {string} */
            status: "PENDING_PAYMENT" | "PAYMENT_CONFIRMING" | "PAID" | "PREPARING" | "MARKING" | "SHIPPED" | "DELIVERED" | "PAYMENT_FAILED" | "CANCELLED" | "EXPIRED";
            firstProductName: string;
            imageUrl: string | null;
            /** Format: int64 */
            itemCount: number;
            /** Format: int32 */
            totalAmount: number;
            /** Format: date-time */
            expiresAt: string;
            /** Format: date-time */
            createdAt: string;
        };
        PageResponseOrderSummaryResponse: {
            items: components["schemas"]["OrderSummaryResponse"][];
            /** Format: int32 */
            page: number;
            /** Format: int32 */
            pageSize: number;
            /** Format: int64 */
            totalCount: number;
        };
        CheckoutItemResponse: {
            /** Format: int64 */
            cartItemId: number;
            productName: string;
            size: string;
            marking: components["schemas"]["OrderMarkingResponse"] | null;
            badge: components["schemas"]["OrderBadgeResponse"] | null;
            /** Format: int32 */
            quantity: number;
            /** Format: int32 */
            amount: number;
            /** @enum {string} */
            status: "ORDERABLE" | "OUT_OF_STOCK" | "NOT_ON_SALE";
        };
        CheckoutResponse: {
            items: components["schemas"]["CheckoutItemResponse"][];
            /** Format: int32 */
            itemsAmount: number;
            /** Format: int32 */
            shippingFee: number;
            /** Format: int32 */
            totalAmount: number;
            customised: boolean;
            orderable: boolean;
        };
        ListedStockResponse: {
            /** Format: int64 */
            variantId: number;
            /** @enum {string} */
            size: "XS" | "S" | "M" | "L" | "XL" | "XXL" | "XXXL" | "XXXXL" | "XXXXXL" | "AGE_7_8" | "AGE_9_10" | "AGE_11_12" | "AGE_13_14" | "ONE_SIZE";
            /** Format: int64 */
            productId: number;
            productName: string;
            imageUrl: string | null;
            /** @enum {string} */
            productStatus: "DRAFT" | "ON_SALE" | "STOPPED";
            /** Format: int32 */
            onHand: number;
            /** Format: int32 */
            reserved: number;
            /** Format: int32 */
            available: number;
        };
        PageResponseListedStockResponse: {
            items: components["schemas"]["ListedStockResponse"][];
            /** Format: int32 */
            page: number;
            /** Format: int32 */
            pageSize: number;
            /** Format: int64 */
            totalCount: number;
        };
        PageResponseStockChangeResponse: {
            items: components["schemas"]["StockChangeResponse"][];
            /** Format: int32 */
            page: number;
            /** Format: int32 */
            pageSize: number;
            /** Format: int64 */
            totalCount: number;
        };
        StockChangeResponse: {
            /** Format: int64 */
            id: number;
            /** @enum {string} */
            type: "RECEIPT" | "ADJUSTMENT" | "RESERVATION" | "RELEASE" | "SALE" | "RESTOCK";
            /** Format: int32 */
            quantity: number;
            /** Format: int32 */
            onHandAfter: number;
            /** Format: int32 */
            reservedAfter: number;
            reason: string;
            /** Format: int64 */
            adminId: number | null;
            /** Format: int64 */
            orderId: number | null;
            /** Format: date-time */
            createdAt: string;
        };
        PageResponseProductSummaryResponse: {
            items: components["schemas"]["ProductSummaryResponse"][];
            /** Format: int32 */
            page: number;
            /** Format: int32 */
            pageSize: number;
            /** Format: int64 */
            totalCount: number;
        };
        ProductSummaryResponse: {
            /** Format: int64 */
            id: number;
            name: string;
            /** Format: int32 */
            price: number;
            /** Format: int32 */
            salePrice: number | null;
            /** @enum {string} */
            status: "DRAFT" | "ON_SALE" | "STOPPED";
            imageUrl: string | null;
            category: components["schemas"]["AdminCategoryResponse"];
            /** Format: int32 */
            available: number;
            /** Format: date-time */
            createdAt: string;
        };
        PageResponsePaymentReviewResponse: {
            items: components["schemas"]["PaymentReviewResponse"][];
            /** Format: int32 */
            page: number;
            /** Format: int32 */
            pageSize: number;
            /** Format: int64 */
            totalCount: number;
        };
        PaymentReviewResponse: {
            /** Format: int64 */
            id: number;
            /** @enum {string} */
            type: "RESULT_UNKNOWN" | "AMOUNT_MISMATCH" | "REFUND_FAILED";
            /** Format: int64 */
            orderId: number;
            /** Format: int32 */
            amount: number;
            /** Format: int32 */
            approvedAmount: number | null;
            /** @enum {string|null} */
            refundStatus: "PENDING" | "COMPLETED" | "FAILED" | null;
            /** Format: date-time */
            createdAt: string;
            /** Format: date-time */
            resolvedAt: string | null;
            /** Format: int64 */
            resolvedBy: number | null;
            note: string | null;
        };
        AdminOrderSummaryResponse: {
            orderNumber: string;
            /** @enum {string} */
            status: "PENDING_PAYMENT" | "PAYMENT_CONFIRMING" | "PAID" | "PREPARING" | "MARKING" | "SHIPPED" | "DELIVERED" | "PAYMENT_FAILED" | "CANCELLED" | "EXPIRED";
            firstProductName: string;
            imageUrl: string | null;
            /** Format: int64 */
            itemCount: number;
            /** Format: int32 */
            totalAmount: number;
            /** Format: date-time */
            expiresAt: string;
            /** Format: date-time */
            createdAt: string;
            /** Format: int64 */
            orderId: number;
            /** Format: int64 */
            memberId: number;
            recipient: string;
        };
        PageResponseAdminOrderSummaryResponse: {
            items: components["schemas"]["AdminOrderSummaryResponse"][];
            /** Format: int32 */
            page: number;
            /** Format: int32 */
            pageSize: number;
            /** Format: int64 */
            totalCount: number;
        };
        AdminOrderResponse: {
            orderNumber: string;
            /** @enum {string} */
            status: "PENDING_PAYMENT" | "PAYMENT_CONFIRMING" | "PAID" | "PREPARING" | "MARKING" | "SHIPPED" | "DELIVERED" | "PAYMENT_FAILED" | "CANCELLED" | "EXPIRED";
            items: components["schemas"]["OrderItemResponse"][];
            /** Format: int32 */
            itemsAmount: number;
            /** Format: int32 */
            shippingFee: number;
            /** Format: int32 */
            totalAmount: number;
            address: components["schemas"]["AddressDetails"];
            /** Format: date-time */
            expiresAt: string;
            /** Format: date-time */
            createdAt: string;
            /** Format: int64 */
            memberId: number;
            /** Format: date-time */
            customisationAgreedAt: string | null;
            statusChanges: components["schemas"]["OrderStatusChangeResponse"][];
            payment: components["schemas"]["PaymentSummary"] | null;
            shipment: components["schemas"]["ShipmentSummary"] | null;
        };
        OrderStatusChangeResponse: {
            /** @enum {string|null} */
            from: "PENDING_PAYMENT" | "PAYMENT_CONFIRMING" | "PAID" | "PREPARING" | "MARKING" | "SHIPPED" | "DELIVERED" | "PAYMENT_FAILED" | "CANCELLED" | "EXPIRED" | null;
            /** @enum {string} */
            to: "PENDING_PAYMENT" | "PAYMENT_CONFIRMING" | "PAID" | "PREPARING" | "MARKING" | "SHIPPED" | "DELIVERED" | "PAYMENT_FAILED" | "CANCELLED" | "EXPIRED";
            reason: string | null;
            /** Format: int64 */
            memberId: number | null;
            /** Format: date-time */
            createdAt: string;
        };
        PaymentSummary: {
            status: string;
            /** Format: int32 */
            amount: number;
            /** Format: int32 */
            approvedAmount: number | null;
            /** Format: date-time */
            requestedAt: string;
            refundStatus: string | null;
            /** Format: int32 */
            refundAmount: number | null;
            refundReason: string | null;
        };
        ShipmentSummary: {
            carrier: string;
            trackingNumber: string;
            /** Format: date-time */
            shippedAt: string;
            /** Format: date-time */
            deliveredAt: string | null;
        };
    };
    responses: never;
    parameters: never;
    requestBodies: never;
    headers: never;
    pathItems: never;
}
export type $defs = Record<string, never>;
export interface operations {
    change: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AddressRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AddressResponse"];
                };
            };
        };
    };
    delete: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    changeDefault: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    changeQuantity: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["QuantityRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CartResponse"];
                };
            };
        };
    };
    delete_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    get: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminProductResponse"];
                };
            };
        };
    };
    change_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ProductRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminProductResponse"];
                };
            };
        };
    };
    changeStatus: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["StatusRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminProductResponse"];
                };
            };
        };
    };
    changeImageOrder: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ImageOrderRequest"];
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    changeBadges: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["BadgesRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminProductResponse"];
                };
            };
        };
    };
    change_2: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PlayerChangeRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PlayerResponse"];
                };
            };
        };
    };
    delete_2: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    change_3: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CategoryChangeRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminCategoryResponse"];
                };
            };
        };
    };
    delete_3: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    changeOrder: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CategoryOrderRequest"];
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    change_4: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["BadgeChangeRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["BadgeResponse"];
                };
            };
        };
    };
    delete_4: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    receive: {
        parameters: {
            query?: never;
            header?: {
                "Fakepay-Signature"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": string;
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    list: {
        parameters: {
            query?: {
                page?: number;
                pageSize?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseOrderSummaryResponse"];
                };
            };
        };
    };
    create: {
        parameters: {
            query?: never;
            header: {
                "Idempotency-Key": string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["OrderRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["OrderResponse"];
                };
            };
        };
    };
    pay: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                orderNumber: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PaymentRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["OrderResponse"];
                };
            };
        };
    };
    cancel: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                orderNumber: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["OrderResponse"];
                };
            };
        };
    };
    signUp: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SignUpRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SignUpResponse"];
                };
            };
        };
    };
    list_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AddressResponse"][];
                };
            };
        };
    };
    add: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AddressRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AddressResponse"];
                };
            };
        };
    };
    add_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CartItemAddRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CartResponse"];
                };
            };
        };
    };
    login: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["LoginRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MemberResponse"];
                };
            };
        };
    };
    receive_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                variantId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ReceiptRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["StockResponse"];
                };
            };
        };
    };
    adjust: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                variantId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AdjustmentRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["StockResponse"];
                };
            };
        };
    };
    list_2: {
        parameters: {
            query?: {
                status?: "DRAFT" | "ON_SALE" | "STOPPED";
                q?: string;
                page?: number;
                pageSize?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseProductSummaryResponse"];
                };
            };
        };
    };
    create_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ProductRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminProductResponse"];
                };
            };
        };
    };
    addSize: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SizeRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminProductResponse"];
                };
            };
        };
    };
    addImage: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: {
            content: {
                "multipart/form-data": {
                    /** Format: binary */
                    file: string;
                };
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ImageResponse"];
                };
            };
        };
    };
    list_3: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PlayerResponse"][];
                };
            };
        };
    };
    add_2: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PlayerAddRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PlayerResponse"];
                };
            };
        };
    };
    retryRefund: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    resolve: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ResolveReviewRequest"];
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    startMarking: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                orderNumber: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    ship: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                orderNumber: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ShipOrderRequest"];
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    prepare: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                orderNumber: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    deliver: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                orderNumber: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    cancel_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                orderNumber: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AdminCancelOrderRequest"];
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    list_4: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminCategoryResponse"][];
                };
            };
        };
    };
    add_3: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CategoryAddRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminCategoryResponse"];
                };
            };
        };
    };
    list_5: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["BadgeResponse"][];
                };
            };
        };
    };
    add_4: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["BadgeAddRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["BadgeResponse"];
                };
            };
        };
    };
    list_6: {
        parameters: {
            query?: {
                group?: "KITS" | "TRAINING" | "CLOTHING" | "RETRO" | "ACCESSORIES";
                categoryId?: number;
                audience?: "MEN" | "WOMEN" | "KIDS";
                clearance?: boolean;
                kitType?: "HOME" | "AWAY" | "THIRD" | "GOALKEEPER";
                size?: "XS" | "S" | "M" | "L" | "XL" | "XXL" | "XXXL" | "XXXXL" | "XXXXXL" | "AGE_7_8" | "AGE_9_10" | "AGE_11_12" | "AGE_13_14" | "ONE_SIZE";
                q?: string;
                sort?: "LATEST" | "PRICE_ASC" | "PRICE_DESC";
                page?: number;
                pageSize?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseListedProductResponse"];
                };
            };
        };
    };
    get_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ProductResponse"];
                };
            };
        };
    };
    filters: {
        parameters: {
            query?: {
                group?: "KITS" | "TRAINING" | "CLOTHING" | "RETRO" | "ACCESSORIES";
                categoryId?: number;
                audience?: "MEN" | "WOMEN" | "KIDS";
                clearance?: boolean;
                kitType?: "HOME" | "AWAY" | "THIRD" | "GOALKEEPER";
                size?: "XS" | "S" | "M" | "L" | "XL" | "XXL" | "XXXL" | "XXXXL" | "XXXXXL" | "AGE_7_8" | "AGE_9_10" | "AGE_11_12" | "AGE_13_14" | "ONE_SIZE";
                q?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ProductFiltersResponse"];
                };
            };
        };
    };
    get_2: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                orderNumber: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["OrderResponse"];
                };
            };
        };
    };
    me: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MemberResponse"];
                };
            };
        };
    };
    get_3: {
        parameters: {
            query: {
                addressId: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CheckoutResponse"];
                };
            };
        };
    };
    get_4: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CartResponse"];
                };
            };
        };
    };
    list_7: {
        parameters: {
            query?: {
                status?: "DRAFT" | "ON_SALE" | "STOPPED";
                q?: string;
                maxAvailable?: number;
                page?: number;
                pageSize?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseListedStockResponse"];
                };
            };
        };
    };
    changes: {
        parameters: {
            query?: {
                page?: number;
                pageSize?: number;
            };
            header?: never;
            path: {
                variantId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseStockChangeResponse"];
                };
            };
        };
    };
    list_8: {
        parameters: {
            query?: {
                resolved?: boolean;
                page?: number;
                pageSize?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponsePaymentReviewResponse"];
                };
            };
        };
    };
    list_9: {
        parameters: {
            query?: {
                status?: "PENDING_PAYMENT" | "PAYMENT_CONFIRMING" | "PAID" | "PREPARING" | "MARKING" | "SHIPPED" | "DELIVERED" | "PAYMENT_FAILED" | "CANCELLED" | "EXPIRED";
                orderNumber?: string;
                orderId?: number;
                page?: number;
                pageSize?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseAdminOrderSummaryResponse"];
                };
            };
        };
    };
    get_5: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                orderNumber: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminOrderResponse"];
                };
            };
        };
    };
    deleteImage: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
                imageId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
}
