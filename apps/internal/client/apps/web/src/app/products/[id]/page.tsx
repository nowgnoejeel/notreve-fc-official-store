import type { Metadata } from 'next';
import { notFound } from 'next/navigation';
import { cache, type ReactNode } from 'react';

import { Breadcrumb } from '@/components/breadcrumb';
import { catalogMessages } from '@/features/catalog/messages';
import { Price } from '@/features/catalog/price';
import { ProductGallery } from '@/features/catalog/product-gallery';
import { productsHref } from '@/features/catalog/product-search';
import { findProduct, type Product } from '@/features/catalog/products';
import { PurchaseForm } from '@/features/catalog/purchase-form';
import { brandImage, type BrandImageName } from '@/lib/brand-image';
import { categoryGroupLabel, menuLabel, type CategoryGroup, type KitType, type Menu } from '@/lib/labels';

const BACK_IMAGE: Record<KitType, BrandImageName> = {
  HOME: 'back-home',
  AWAY: 'back-away',
  THIRD: 'back-third',
  GOALKEEPER: 'back-goalkeeper',
};

/** 상품 API에는 배지의 이미지가 없어 이름으로 찾는다. 없는 배지는 미리보기에 로고를 그리지 않는다. */
const BADGE_IMAGE = new Map<string, BrandImageName>([
  ['Reimerp League Player', 'badge-reimerp-league-player'],
  ['RL Player And No Room For Racism', 'badge-no-room-for-racism'],
]);

/** 제목과 본문이 같은 요청에서 한 번만 조회한다. */
const getProduct = cache(async (idParam: string) => {
  const id = /^\d+$/.test(idParam) ? Number(idParam) : NaN;
  return (Number.isSafeInteger(id) && (await findProduct(id))) || notFound();
});

export async function generateMetadata({ params }: PageProps<'/products/[id]'>): Promise<Metadata> {
  const product = await getProduct((await params).id);
  return { title: product.name, description: product.description };
}

export default async function ProductPage({ params }: PageProps<'/products/[id]'>) {
  const product = await getProduct((await params).id);
  const soldOut = product.variants.every((variant) => variant.soldOut);
  const { category } = product;

  return (
    <>
      <Breadcrumb
        links={[
          { href: groupHref(category.group), label: categoryGroupLabel[category.group] },
          { href: productsHref({ category: category.id }), label: category.name },
        ]}
        current={product.name}
      />
      <div className="grid gap-4 px-4 pt-4 wide:grid-cols-[minmax(0,1fr)_minmax(0,470px)] wide:gap-11 wide:pl-7.5 wide:pr-13">
        <ProductGallery name={product.name} images={product.images} />
        <div>
          <h1 className="text-[17px] font-semibold">{product.name}</h1>
          <p className="mb-4.5 mt-2.5 text-sm">{soldOut ? catalogMessages.soldOut : catalogMessages.available}</p>
          <Price price={product.price} salePrice={product.salePrice} />
          <PurchaseForm
            product={product}
            backImage={product.kitType && brandImage(BACK_IMAGE[product.kitType])}
            badgeImages={badgeImages(product)}
          />
          <div className="mt-6 border-b border-line">
            <Detail title={catalogMessages.description} open>
              {product.description}
            </Detail>
            <Detail title={catalogMessages.delivery}>{catalogMessages.deliveryText}</Detail>
            <Detail title={catalogMessages.cancellation}>{catalogMessages.cancellationText}</Detail>
          </div>
        </div>
      </div>
    </>
  );
}

/** 같은 이름의 메뉴로 연결한다. Clothing처럼 메뉴가 없는 묶음은 연결하지 않는다. */
function groupHref(group: CategoryGroup): string | undefined {
  return Object.hasOwn(menuLabel, group) ? productsHref({ menu: group as Menu }) : undefined;
}

/** 배지 ID별 로고 */
function badgeImages({ badges }: Product): Record<number, string> {
  return Object.fromEntries(
    badges.flatMap(({ id, name }) => {
      const image = BADGE_IMAGE.get(name);
      return image ? [[id, brandImage(image)]] : [];
    }),
  );
}

function Detail({ title, open, children }: { title: string; open?: boolean; children: ReactNode }) {
  return (
    <details open={open} className="group border-t border-line py-5">
      <summary className="flex list-none items-center justify-between text-base font-semibold [&::-webkit-details-marker]:hidden">
        {title}
        <span
          aria-hidden="true"
          className="mr-1.5 size-2.5 rotate-45 border-b-2 border-r-2 border-ink transition-transform group-open:rotate-225"
        />
      </summary>
      <p className="mt-2.5 whitespace-pre-line text-sm">{children}</p>
    </details>
  );
}
