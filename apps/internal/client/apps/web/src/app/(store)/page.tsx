import Link from 'next/link';

import { buttonStyles } from '@/components/button';
import { catalogMessages } from '@/features/catalog/messages';
import { MENUS } from '@/features/catalog/menus';
import { ProductRail } from '@/features/catalog/product-rail';
import { productsHref } from '@/features/catalog/product-search';
import { findProducts } from '@/features/catalog/products';
import { brandImage, type BrandImageName } from '@/lib/brand-image';
import { commonMessages } from '@/lib/labels';

export default async function HomePage() {
  const [kits, latest] = await Promise.all([
    findProducts({ ...MENUS.kits.search, sort: 'LATEST', page: 0, pageSize: 6 }),
    findProducts({ sort: 'LATEST', page: 0, pageSize: 14 }),
  ]);
  const kitIds = new Set(kits.items.map((product) => product.id));
  const newIn = latest.items.filter((product) => !kitIds.has(product.id));

  return (
    <>
      <h1 className="sr-only">{commonMessages.storeName}</h1>
      <Banner
        image="banner-1"
        alt={catalogMessages.saleBannerAlt}
        href={productsHref(MENUS.clearance.search)}
        action={catalogMessages.shopSale}
      />
      <ProductRail title={catalogMessages.kitsHeading} href={productsHref(MENUS.kits.search)} products={kits.items} />
      <section className="mt-11">
        <img src={brandImage('banner-2')} alt="" className="w-full" />
        <div className="grid grid-cols-2 text-center">
          <Promotion title={catalogMessages.winterTraining} href={productsHref(MENUS.training.search)} />
          <Promotion title={catalogMessages.gifts} href={productsHref(MENUS.accessories.search)} />
        </div>
      </section>
      <div className="mt-8 grid gap-11">
        <Banner
          image="banner-3"
          alt={catalogMessages.collectionBannerAlt}
          href={productsHref(MENUS.men.search)}
          action={catalogMessages.shopMen}
        />
        <Banner
          image="banner-4"
          alt={catalogMessages.retroBannerAlt}
          href={productsHref(MENUS.retro.search)}
          action={catalogMessages.shopRetro}
        />
      </div>
      <ProductRail title={catalogMessages.newInHeading} href={productsHref()} products={newIn} />
    </>
  );
}

function Banner({ image, alt, href, action }: { image: BrandImageName; alt: string; href: string; action: string }) {
  return (
    <section className="relative">
      <img src={brandImage(image)} alt={alt} className="w-full" />
      {/* 좁은 화면에서는 버튼이 그림의 글자를 가리지 않게 아래에 둔다. */}
      <Link href={href} className={`${buttonStyles.primary} w-full wide:absolute wide:bottom-8 wide:left-8 wide:w-auto`}>
        {action}
      </Link>
    </section>
  );
}

function Promotion({ title, href }: { title: string; href: string }) {
  return (
    <div className="px-2 py-4 wide:p-5.5">
      <h2 className="mb-3.5 text-[19px] wide:text-[26px]">{title}</h2>
      <Link href={href} className={buttonStyles.primary} aria-label={`${catalogMessages.shopNow}: ${title}`}>
        {catalogMessages.shopNow}
      </Link>
    </div>
  );
}
