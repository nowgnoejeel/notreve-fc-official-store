import type { Metadata } from 'next';
import { notFound } from 'next/navigation';
import { cache, type ReactNode } from 'react';

import { Breadcrumb } from '@/components/breadcrumb';
import { catalogMessages } from '@/features/catalog/messages';
import { Price } from '@/features/catalog/price';
import { ProductGallery } from '@/features/catalog/product-gallery';
import { productsHref } from '@/features/catalog/product-search';
import { findProduct } from '@/features/catalog/products';
import { categoryLabel, sizeLabel } from '@/lib/labels';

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
  const category = product.categories[0];

  return (
    <>
      <Breadcrumb
        links={category && [{ href: productsHref({ category }), label: categoryLabel[category] }]}
        current={product.name}
      />
      <div className="grid gap-4 px-4 pt-4 wide:grid-cols-[minmax(0,1fr)_minmax(0,470px)] wide:gap-11 wide:pl-7.5 wide:pr-13">
        <ProductGallery name={product.name} images={product.images} />
        <div>
          <h1 className="text-[17px] font-semibold">{product.name}</h1>
          <p className="mb-4.5 mt-2.5 text-sm">{soldOut ? catalogMessages.soldOut : catalogMessages.available}</p>
          <Price price={product.price} salePrice={product.salePrice} />
          <h2 className="mb-2.5 mt-6.5 font-medium">{catalogMessages.size}</h2>
          <ul className="grid grid-cols-4 gap-3">
            {product.variants.map((variant) => (
              <li
                key={variant.id}
                className={`grid h-12 place-items-center border text-center text-sm font-semibold ${
                  variant.soldOut ? 'border-line bg-surface text-muted' : 'border-control'
                }`}
              >
                {variant.soldOut ? <s>{sizeLabel[variant.size]}</s> : sizeLabel[variant.size]}
                {variant.soldOut && <span className="sr-only">{catalogMessages.soldOut}</span>}
              </li>
            ))}
          </ul>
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
