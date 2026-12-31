import Link from 'next/link';

import { catalogMessages } from './messages';
import { Price } from './price';
import type { ListedProduct } from './products';

export function ProductCard({ product }: { product: ListedProduct }) {
  return (
    <Link href={`/products/${product.id}`} className="group block h-full">
      <div className="relative overflow-hidden">
        <img
          src={product.imageUrl}
          alt=""
          className="aspect-square w-full object-contain transition-transform duration-300 group-hover:scale-[1.03]"
        />
        {product.soldOut && (
          <span className="absolute left-0 top-0 border border-ink bg-white px-2 py-0.5 text-[13px] font-semibold">
            {catalogMessages.soldOut}
          </span>
        )}
      </div>
      <h3 className="mb-1.5 mt-3 text-sm group-hover:underline group-hover:underline-offset-4">{product.name}</h3>
      <Price price={product.price} salePrice={product.salePrice} />
    </Link>
  );
}
